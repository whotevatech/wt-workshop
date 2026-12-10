# Optional artwork rebuilds

All final textures and models are already in src/main/resources. Building the mod needs Java 21 and Gradle; Node is only needed to rebuild artwork.

From this project root, run these in order:

1. node tools/build-review-textures.cjs
2. node tools/build-visual-refinements.cjs
3. node tools/build-modifier-overlays.cjs

The source artwork used by these scripts is included under art-source. The PNG helper uses only Node built-in modules.

For the separate BeeBlock addon accents, also run: node tools/build-bee-overlays.cjs

## Approved artwork (0.8.1 / BeeBlock 0.2.1)

The four legacy generators automatically restore the reviewed final assets from art-source/approved-workshop after generating their intermediates. This preserves the new tool silhouettes, modifier alignment, workstation textures, and vise model. Run node tools/apply-approved-artwork.cjs to restore them directly. Normal Gradle builds do not need Node.

Edit the approved master and matching final resource together, then update its SHA-256 entry in SHA256SUMS.json. A checksum mismatch stops restoration before any output is copied. Keep the vise model synchronized with StationBlock.SHAPE.
