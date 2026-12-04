"""Apply SbaGram launcher branding to the patched Telegram checkout."""
from pathlib import Path
import re
import shutil
import sys

checkout = Path(sys.argv[1])
root = Path(__file__).resolve().parents[1]
properties = checkout / "gradle.properties"
original = properties.read_text()
updated, count = re.subn(r"^APP_PACKAGE=.*$", "APP_PACKAGE=io.github.afimin128899.sbagram",
                         original, flags=re.MULTILINE)
if count != 1:
    raise ValueError(f"Expected exactly one APP_PACKAGE in {properties}")
properties.write_text(updated)

for module in ("TMessagesProj", "TMessagesProj_AppStandalone"):
    res = checkout / module / "src/main/res"
    for strings in res.glob("values*/strings.xml"):
        original = strings.read_text()
        updated = re.sub(r'(<string name="AppName(?:Beta)?">)[^<]*(</string>)',
                         r"\g<1>SbaGram\g<2>", original)
        if updated != original:
            strings.write_text(updated)

res = checkout / "TMessagesProj_AppStandalone/src/main/res"
manifest = checkout / "TMessagesProj/config/release/AndroidManifest_standalone.xml"
original = manifest.read_text()
launcher = '"@mipmap/ic_launcher_sa"'
if launcher not in original:
    raise ValueError(f"Expected the standalone launcher icon in {manifest}")
manifest.write_text(original.replace(launcher, '"@drawable/sbagram_launcher"'))
drawable = res / "drawable-nodpi"
drawable.mkdir(parents=True, exist_ok=True)
shutil.copyfile(root / "assets/sbagram-icon.png", drawable / "sbagram_launcher.png")

update = checkout / "TMessagesProj/src/main/java/org/telegram/margelet/MargeletUpdate.java"
original = update.read_text()
old_endpoint = 'private static final String FILE = "version.json";'
new_endpoint = ('private static final String FILE = '
                '"https://raw.githubusercontent.com/Afimin128899/SbaGram/main/version.json";')
if original.count(old_endpoint) != 1:
    raise ValueError(f"Expected the upstream update endpoint in {update}")
update.write_text(original.replace(old_endpoint, new_endpoint))
