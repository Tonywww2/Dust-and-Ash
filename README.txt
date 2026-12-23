Dust and Ash for Minecraft 1.20.1 (Forge), 1.21.1, 26.1.2 and 26.4.1 (NeoForge)
https://www.curseforge.com/minecraft/mc-mods/dust-and-ash

Dust settles and ash remains. Gather elemental Dust, refine alloys, build
processing machines, and control a modular fission reactor.

Build layout
------------

Stonecutter owns the version tree. The shared Java and resource sources remain under
src/main, while version-specific dependency coordinates live under versions.

	1.20.1-forge      Java 17, the active node
	1.21.1-neoforge   Java 21
	26.1.2-neoforge   Java 25
	26.4.1-neoforge   Java 25

The code is described in docs/ARCHITECTURE.md, the versions in docs/MULTIVERSION.md.

Common commands
---------------

Build the jars of all versions:
	gradlew.bat buildAllVersions

Build one version:
	gradlew.bat :1.20.1-forge:build

Check the dependency rules between the packages:
	gradlew.bat :1.20.1-forge:test

Run the tests inside a game server:
	gradlew.bat :1.20.1-forge:runGameTestServer

Start a client:
	gradlew.bat :1.20.1-forge:runClient

The distributable jars are written to:
	versions/<node>/build/libs/
