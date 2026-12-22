using System;
using System.Diagnostics;
using System.IO;
using System.IO.Compression;
using System.Reflection;
using System.Windows.Forms;

internal static class Launcher
{
    [STAThread]
    private static void Main()
    {
        string workDir = Path.Combine(Path.GetTempPath(), "LighthouseLetters-" + Guid.NewGuid().ToString("N"));
        try
        {
            Directory.CreateDirectory(workDir);
            string archivePath = Path.Combine(workDir, "game.zip");
            using (Stream resource = Assembly.GetExecutingAssembly().GetManifestResourceStream("game.zip"))
            {
                if (resource == null) throw new InvalidOperationException("The game archive is missing.");
                using (FileStream archive = File.Create(archivePath)) resource.CopyTo(archive);
            }

            string appDir = Path.Combine(workDir, "game");
            ZipFile.ExtractToDirectory(archivePath, appDir);
            File.Delete(archivePath);
            string gameDir = Path.Combine(appDir, "Lighthouse-Letters");
            var start = new ProcessStartInfo(Path.Combine(gameDir, "Lighthouse-Letters.exe"));
            start.WorkingDirectory = gameDir;
            using (Process game = Process.Start(start))
            {
                if (game == null) throw new InvalidOperationException("Could not start the game.");
                game.WaitForExit();
                if (game.ExitCode != 0) throw new InvalidOperationException("The game exited with code " + game.ExitCode + ".");
            }
        }
        catch (Exception ex)
        {
            MessageBox.Show("Could not run Lighthouse Letters:\n\n" + ex.Message, "Lighthouse Letters",
                MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
        finally
        {
            try
            {
                if (Directory.Exists(workDir)) Directory.Delete(workDir, true);
            }
            catch (IOException ex)
            {
                MessageBox.Show("Could not remove temporary game files:\n\n" + ex.Message, "Lighthouse Letters",
                    MessageBoxButtons.OK, MessageBoxIcon.Warning);
            }
            catch (UnauthorizedAccessException ex)
            {
                MessageBox.Show("Could not remove temporary game files:\n\n" + ex.Message, "Lighthouse Letters",
                    MessageBoxButtons.OK, MessageBoxIcon.Warning);
            }
        }
    }
}
