# Approved Workshop artwork masters

Reviewed and integrated for Workshop 0.8.1 Beta 1 / BeeBlock 0.2.1 Beta 1.

Sources: WT-Workshop-Tools-And-Parts-TC.zip (tools and parts), wt-textures-tc (1).zip (eight static workstation textures), wt-toolstation-vise.zip (vise model and metal texture).

The assets tree is the reviewed source of truth. SHA256SUMS.json covers every asset. tools/apply-approved-artwork.cjs validates the full manifest and restores each namespace to its own mod. Legacy generators invoke it after their original generation passes.

The supplied vise shape is integrated into src/main/java/net/wtworkshop/station/StationBlock.java. All 19 visual elements are contained in its simplified shape.
