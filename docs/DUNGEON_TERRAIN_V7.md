# V7 terrain integration

New saves only: foundations for expanded ridge silhouettes and tree-root feet follow each column down to the first solid terrain within the saved bounds. Existing platform foundations can reach the bottom of the reservation rather than stopping at a constant local depth. These are limited supports, not blanket terrain replacement; landscape blocks and surface approach layouts are unchanged. Previously serialized architecture versions retain their original behavior.

The haunted warship natural site sampler now checks the V5 salvage tender's corners, center and gangway in the same orientation as the main hull. This rejects potentially stranded tender sites but may reduce the number of valid coast-adjacent ship locations. No spacing or biome configuration changes.

Regression: local simulated placement on uneven ground matches whole-piece and chunk-by-chunk for all 36 structure/rotation combinations; 45 outer supply positions remain approachable in the simpler flat simulation. A NeoForge GameTest exercises a raised ridge over air, checking contact with solid ground and chunk clipping. Runtime BoP generation and actual screenshots remain to be tested.
