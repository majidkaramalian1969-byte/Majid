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

    [STAThread]
    static void Main()
    {
        try
        {
            string mc = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), ".minecraft");
            if (!Directory.Exists(mc))
            {
                Show("پوشه‌ی ‎.minecraft پیدا نشد. اول ماینکرفت رو یک بار اجرا کن.", MessageBoxButtons.OK, MessageBoxIcon.Error);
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
            Show("نصب شد. بازی رو با پروفایل Forge 1.8.9 اجرا کن.\nمنو: Right Shift\nپک رو از Options > Resource Packs فعال کن.", MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
        catch (Exception ex)
        {
            Show("نصب انجام نشد:\n" + ex.Message, MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }
}
