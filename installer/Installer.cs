using System;
using System.IO;
using System.Reflection;
using System.Windows.Forms;

static class Installer
{
    const string Title = "FA Client";
    const MessageBoxOptions Rtl = MessageBoxOptions.RtlReading | MessageBoxOptions.RightAlign;

    static DialogResult Show(string text, MessageBoxButtons buttons, MessageBoxIcon icon)
    {
        return MessageBox.Show(text, Title, buttons, icon, MessageBoxDefaultButton.Button1, Rtl);
    }

    static void Extract(string resource, string target)
    {
        using (Stream input = Assembly.GetExecutingAssembly().GetManifestResourceStream(resource))
        using (FileStream output = File.Create(target))
            input.CopyTo(output);
    }

    static string Pick(string description)
    {
        using (FolderBrowserDialog dialog = new FolderBrowserDialog())
        {
            dialog.Description = description;
            return dialog.ShowDialog() == DialogResult.OK ? dialog.SelectedPath : null;
        }
    }

    // Copies only what is missing, so nothing already in the target is replaced.
    static void CopyFolder(string from, string to)
    {
        if (!Directory.Exists(from)) return;
        Directory.CreateDirectory(to);
        foreach (string file in Directory.GetFiles(from))
        {
            string target = Path.Combine(to, Path.GetFileName(file));
            if (!File.Exists(target)) File.Copy(file, target);
        }
        foreach (string dir in Directory.GetDirectories(from))
            CopyFolder(dir, Path.Combine(to, Path.GetFileName(dir)));
    }

    static void Import(string from, string to)
    {
        if (string.Equals(Path.GetFullPath(from).TrimEnd('\\'), Path.GetFullPath(to).TrimEnd('\\'), StringComparison.OrdinalIgnoreCase)) return;
        foreach (string name in new[] { "options.txt", "optionsof.txt", "servers.dat" })
        {
            string source = Path.Combine(from, name);
            if (!File.Exists(source)) continue;
            string target = Path.Combine(to, name);
            // Keep the first backup of the original file.
            if (File.Exists(target) && !File.Exists(target + ".bak")) File.Copy(target, target + ".bak");
            File.Copy(source, target, true);
        }
        foreach (string name in new[] { "resourcepacks", "shaderpacks", "config" })
            CopyFolder(Path.Combine(from, name), Path.Combine(to, name));
    }

    [STAThread]
    static void Main()
    {
        try
        {
            string mc = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), ".minecraft");
            DialogResult where = Show("تو پوشه‌ی پیش‌فرض ماینکرفت نصب بشه؟\n" + mc + "\n\nبرای انتخاب پوشه‌ی لانچر دیگه No رو بزن.", MessageBoxButtons.YesNoCancel, MessageBoxIcon.Question);
            if (where == DialogResult.Cancel) return;
            if (where == DialogResult.No) mc = Pick("پوشه‌ی بازی لانچرت رو انتخاب کن");
            if (mc == null) return;
            if (!Directory.Exists(mc))
            {
                Show("این پوشه پیدا نشد. اول ماینکرفت رو یک بار اجرا کن.", MessageBoxButtons.OK, MessageBoxIcon.Error);
                return;
            }
            bool forge = false;
            string versions = Path.Combine(mc, "versions");
            if (Directory.Exists(versions))
                foreach (string dir in Directory.GetDirectories(versions))
                {
                    string name = Path.GetFileName(dir).ToLowerInvariant();
                    if (name.Contains("1.8.9") && name.Contains("forge")) forge = true;
                }
            string question = "کلاینت و FA Pack نصب بشن؟ اول ماینکرفت رو ببند.";
            if (!forge) question = "Forge 1.8.9 پیدا نشد؛ بدون اون کلاینت اجرا نمی‌شه.\n\n" + question;
            if (Show(question, MessageBoxButtons.YesNo, MessageBoxIcon.Question) != DialogResult.Yes) return;

            string mods = Path.Combine(mc, "mods");
            string packs = Path.Combine(mc, "resourcepacks");
            Directory.CreateDirectory(mods);
            Directory.CreateDirectory(packs);
            Extract("FAClient.jar", Path.Combine(mods, "FAClient-1.0.0.jar"));
            Extract("FAPack.zip", Path.Combine(packs, "FA Pack 1.1.zip"));
            if (Show("تنظیمات، لیست سرورها و پک‌ها از یه پوشه‌ی دیگه هم منتقل بشن؟", MessageBoxButtons.YesNo, MessageBoxIcon.Question) == DialogResult.Yes)
            {
                string old = Pick("پوشه‌ی بازی قبلیت رو انتخاب کن");
                if (old != null) Import(old, mc);
            }
            Show("نصب شد. بازی رو با پروفایل Forge 1.8.9 اجرا کن.\nمنو: Right Shift\nپک رو از Options > Resource Packs فعال کن.", MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
        catch (Exception ex)
        {
            Show("نصب انجام نشد:\n" + ex.Message, MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }
}
