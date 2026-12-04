"""Upload LittleBean to Google Play: bundle, store listing, graphics and a track release.

Everything happens in one Play "edit", which is validated and then committed (or discarded
with --dry-run). Listing text and graphics come from fastlane/metadata/android/<lang>/.

    pip install google-api-python-client google-auth
    python scripts/play_publish.py --sa path/to/service-account.json --dry-run
    python scripts/play_publish.py --sa path/to/service-account.json --track internal

The service account needs "Release apps to testing tracks" and "Manage store presence"
permissions for this app in Play Console (Users and permissions).
"""

import argparse
import pathlib
import re
import sys

from google.oauth2 import service_account
from googleapiclient.discovery import build
from googleapiclient.errors import HttpError
from googleapiclient.http import MediaFileUpload

PACKAGE = "com.phoenixdev.kickybean"
ROOT = pathlib.Path(__file__).resolve().parent.parent
METADATA = ROOT / "fastlane" / "metadata" / "android"
AAB = ROOT / "app" / "build" / "outputs" / "bundle" / "release" / "app-release.aab"


def read(path: pathlib.Path) -> str:
    return path.read_text(encoding="utf-8").strip()


def version_code() -> int:
    gradle = (ROOT / "app" / "build.gradle.kts").read_text(encoding="utf-8")
    return int(re.search(r"versionCode\s*=\s*(\d+)", gradle).group(1))


def version_name() -> str:
    gradle = (ROOT / "app" / "build.gradle.kts").read_text(encoding="utf-8")
    return re.search(r'versionName\s*=\s*"([^"]+)"', gradle).group(1)


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--sa", required=True, help="service account JSON key")
    ap.add_argument("--track", default="internal", help="internal, alpha (closed), beta (open) or production")
    ap.add_argument("--status", default="completed", help="completed, draft, inProgress or halted")
    ap.add_argument("--metadata-lang", default="en-US", help="folder under fastlane/metadata/android")
    ap.add_argument("--listing-lang", help="Play language code for the listing (default: the app's default language)")
    ap.add_argument("--skip-bundle", action="store_true", help="don't upload a bundle or change a track")
    ap.add_argument("--skip-listing", action="store_true", help="don't change the store listing or graphics")
    ap.add_argument("--testers-group", action="append", default=[], help="Google Group email to add as testers")
    ap.add_argument("--dry-run", action="store_true", help="validate, then discard the edit")
    ap.add_argument(
        "--no-review", action="store_true",
        help="commit without sending for review; send it from Play Console. Needed after a rejection, "
        "when Play refuses to validate edits that would go straight to review",
    )
    args = ap.parse_args()

    creds = service_account.Credentials.from_service_account_file(
        args.sa, scopes=["https://www.googleapis.com/auth/androidpublisher"]
    )
    edits = build("androidpublisher", "v3", credentials=creds, cache_discovery=False).edits()
    meta = METADATA / args.metadata_lang
    edit_id = edits.insert(packageName=PACKAGE, body={}).execute()["id"]
    print(f"edit {edit_id}")

    try:
        details = edits.details().get(packageName=PACKAGE, editId=edit_id).execute()
        lang = args.listing_lang or details.get("defaultLanguage", "en-US")
        print(f"default language: {details.get('defaultLanguage')}; listing language: {lang}")

        if not args.skip_listing:
            edits.listings().update(
                packageName=PACKAGE, editId=edit_id, language=lang,
                body={
                    "language": lang,
                    "title": read(meta / "title.txt"),
                    "shortDescription": read(meta / "short_description.txt"),
                    "fullDescription": read(meta / "full_description.txt"),
                },
            ).execute()
            print("listing text updated")
            images = meta / "images"
            uploads = [("icon", images / "icon.png"), ("featureGraphic", images / "featureGraphic.png")]
            uploads += [("phoneScreenshots", p) for p in sorted((images / "phoneScreenshots").glob("*.png"))]
            for kind in {k for k, _ in uploads}:
                edits.images().deleteall(packageName=PACKAGE, editId=edit_id, language=lang, imageType=kind).execute()
            for kind, path in uploads:
                edits.images().upload(
                    packageName=PACKAGE, editId=edit_id, language=lang, imageType=kind,
                    media_body=MediaFileUpload(str(path), mimetype="image/png"),
                ).execute()
            print(f"{len(uploads)} graphics uploaded")

        if not args.skip_bundle:
            code = version_code()
            existing = edits.bundles().list(packageName=PACKAGE, editId=edit_id).execute().get("bundles", [])
            if any(b["versionCode"] == code for b in existing):
                # Already on Play (e.g. promoting an internal build to closed testing): reuse it.
                print(f"bundle versionCode {code} is already on Play; reusing it")
            else:
                if not AAB.exists():
                    sys.exit(f"{AAB} is missing: run ./gradlew bundleRelease first")
                bundle = edits.bundles().upload(
                    packageName=PACKAGE, editId=edit_id,
                    media_body=MediaFileUpload(str(AAB), mimetype="application/octet-stream", resumable=True),
                ).execute()
                print(f"bundle uploaded: versionCode {bundle['versionCode']}")
                if bundle["versionCode"] != code:
                    sys.exit(f"bundle versionCode {bundle['versionCode']} doesn't match build.gradle.kts ({code})")
            notes_file = meta / "changelogs" / f"{code}.txt"
            release = {"name": f"{version_name()} ({code})", "versionCodes": [str(code)], "status": args.status}
            if notes_file.exists():
                release["releaseNotes"] = [{"language": lang, "text": read(notes_file)}]
            edits.tracks().update(
                packageName=PACKAGE, editId=edit_id, track=args.track,
                body={"track": args.track, "releases": [release]},
            ).execute()
            print(f"{args.track} track: release {release['name']} ({args.status})")

        if args.testers_group:
            edits.testers().update(
                packageName=PACKAGE, editId=edit_id, track=args.track,
                body={"googleGroups": args.testers_group},
            ).execute()
            print(f"{args.track} testers: {', '.join(args.testers_group)}")

        if not args.no_review:
            edits.validate(packageName=PACKAGE, editId=edit_id).execute()
            print("edit validated")
        if args.dry_run:
            edits.delete(packageName=PACKAGE, editId=edit_id).execute()
            print("dry run: edit discarded")
        else:
            edits.commit(
                packageName=PACKAGE, editId=edit_id, changesNotSentForReview=args.no_review or None,
            ).execute()
            print("edit committed" + (" (not sent for review: send it from Play Console)" if args.no_review else ""))
        return 0
    except HttpError as err:
        print(f"Play API error {err.resp.status}: {err._get_reason()}", file=sys.stderr)
        try:
            edits.delete(packageName=PACKAGE, editId=edit_id).execute()
        except HttpError:
            pass
        return 1


if __name__ == "__main__":
    sys.exit(main())
