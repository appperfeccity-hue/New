# @wallcraft/babylon-core

Shared, stateless Babylon.js building blocks for the Designer and Consultant workspaces
(Architecture Spec §8). The library renders what it is given and owns **no business state and no business rules**:
zone polygons, dimensions and SKU colours come from the backend read models.

| Folder       | Responsibility                                                    |
|--------------|-------------------------------------------------------------------|
| `engine`     | Engine and scene creation / disposal                              |
| `camera`     | Orthographic front camera and orbit camera                        |
| `materials`  | Colour parsing, finish materials keyed by colour                  |
| `lighting`   | Standard hemispheric + directional rig                            |
| `assets`     | Texture loading helpers                                           |
| `geometry`   | Pure polygon helpers (area, centroid, bounds, triangulation)      |
| `rendering`  | `renderWall()` – builds wall, zone panels, placement markers      |

Units: the scene uses metres; inputs are millimetres (`MM_TO_M`).
