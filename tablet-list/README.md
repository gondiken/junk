# Tablet list

An F-Droid repository holding the newest version of every game in this repo, so an Android device can install them
all and keep them up to date.

**Install:** in [F-Droid](https://f-droid.org), add this repository (or scan its QR code):

    https://raw.githubusercontent.com/gondiken/junk/claude/project-thread-h4tpdg/tablet-list/repo?fingerprint=C06E88918D4452797E9766C2057F327AB9F3DF2629BBEC06F6D8FE69D43B9509

- `repo/` is what F-Droid reads. It is generated; don't edit it by hand.
- `update.py` rebuilds it from the APKs. It takes the highest version code of each game, and refuses a version that
  devices could not install over the last one (lower version code, or another signing key).
- `games.json` has the one-line description of each game. Only games listed here are
  published; a new one is left out until it gets a line.

## Publish new versions

    sudo apt-get install aapt apksigner
    pip install fdroidserver pillow
    python update.py <folder with one subfolder of APKs per game> <private folder with the list's signing key>
    git add -A . && git commit && git push

The list's signing key is not in this repo and must never be. If it is lost, every device has to add the list again.
The address contains the branch name, so don't rename or delete the branch.
