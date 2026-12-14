> [!IMPORTANT]
> **This is an unofficial Minecraft 26.3 (Fabric / Create Fly) port, made with AI.**
> The porting work (code changes, data conversion and test runs) was done by **Claude**, an AI model by
> Anthropic, directed by the owner of this repository. Treat the code as AI-written: it has not had a
> line-by-line human review.
>
> It is not made or endorsed by the original author. Please report problems with this port here, not to them.
>
> - **Started from:** [tom5454/Create-Contraption-Terminals](https://github.com/tom5454/Create-Contraption-Terminals) 1.4.0 (NeoForge 1.21.1)
> - **Changes:** ported to Fabric 26.3, Create Fly 6.0.9-3 and Tom's Simple Storage 2.12.2 (Fabric); see "This port" below
> - **Testing:** checked on a headless test server and a test client (see below); not yet played by a person
> - **License:** MIT, as before (see `LICENSE`)
> - **Modified:** December 2026

## This port

- Needs Create Fly 26.3-6.0.9-3 or a newer 6.0.x, Tom's Simple Storage 26.3-2.12.2-fabric or newer, and Fabric API.
  Install it on both the server and the client.
- Same features as 1.4.0: storage and crafting terminals on an assembled contraption open the whole contraption
  inventory, and a terminal next to an Item Vault sees the whole vault. Tooltip and Ponder scene included.
- Differences from the original:
  - Create Fly keeps contraption items in a vanilla `Container`; the terminals reach it through Fabric's transfer API
    (`ContainerStorage`), which is what Tom's Storage tracks on Fabric.
  - Changing a terminal's sort, search or mode settings on a contraption is saved with the contraption (the original
    saved only the sort setting).
  - Registrate and the data generators were removed; the language files and the Ponder scene are plain resources. The
    Ponder scene was upgraded to the 26.3 structure format, with Tom's Storage's renamed terminal id.
- As in the original, contraptions that already had terminals must be reassembled after installing the mod.
- Build with Java 25: `./gradlew build`. In-game checks: `./gradlew runGametest` (server: terminals on a turning and
  a stopped contraption see, take and store items, overflow comes back, the menus open, vault detection) and
  `./gradlew runClientGametest` (client: right-clicks both terminals on a contraption and opens the Ponder scene,
  taking screenshots). Both run in throwaway folders under `build/`.

The original author's description follows.

This mod add compatibility between Tom's Simple Storage Terminals and Create. This mod requires [Create](https://www.curseforge.com/minecraft/mc-mods/create) and [Tom's Simple Storage](https://www.curseforge.com/minecraft/mc-mods/toms-storage).
Or [Create Fabric](https://www.curseforge.com/minecraft/mc-mods/create-fabric) and [Tom's Simple Storage Fabric](https://www.curseforge.com/minecraft/mc-mods/toms-storage-fabric)
[![Downloads](https://cf.way2muchnoise.eu/full_1059879_downloads.svg)](https://www.curseforge.com/minecraft/mc-mods/create-contraption-terminals) [![Supported versions](https://cf.way2muchnoise.eu/versions/1059879.svg)](https://www.curseforge.com/minecraft/mc-mods/create-contraption-terminals) [![Modrinth Downloads](https://img.shields.io/modrinth/dt/gOPAFzp0?color=30b27c&label=Modrinth%20Downloads&logo=modrinth)](https://modrinth.com/mod/gOPAFzp0)  

Allows using Tom's Simple Storage terminals to access the entire assembled contraption inventory.

![Terminals on a Train](https://cdn.modrinth.com/data/gOPAFzp0/images/3f9eaa8b5f8decb0d119381f933403e219236efc.png)  
![Pondering Terminals](https://cdn.modrinth.com/data/gOPAFzp0/images/e3bb0177b40e2ff0f4e98472681992b60a22f80b.png)  
Existing contraptions with terminals have to be reassembled after installing the mod.
