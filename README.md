# browser

## Extract LiteBrowser.zip

The repository includes a safe ZIP extraction script and a manual GitHub Actions workflow.

### Run from GitHub (recommended)

1. Open the **Actions** tab.
2. Select **Extract LiteBrowser ZIP**.
3. Press **Run workflow**.
4. Wait for the workflow to finish successfully.
5. The extracted files will be committed into the `LiteBrowser/` folder.

### Run locally

Requires Python 3:

```bash
python tools/extract_zip.py LiteBrowser.zip LiteBrowser
```

The extractor rejects path traversal, symbolic links, encrypted entries, archives with more than 20,000 entries, and archives exceeding 512 MiB uncompressed.
