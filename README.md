# Mystery Cat (Fabric, Minecraft 1.21.10)

**Mystery Cat Spawn Egg** (Creative > Spawn Eggs, or `/give @s mystery_cat:mystery_cat_spawn_egg`)

1. Right-click a block: a vanilla cat spawns with a random variant (tabby, black, red, siamese, british shorthair, calico, persian, ragdoll, white, jellie, all black).
2. After 5 seconds of levitating, spinning, lightning and soul fire it transforms into a **Creepy Cat**, which keeps the variant's colors.
3. The Creepy Cat walks on two legs and has two arms. When a creeper is within 16 blocks it:
   - walks up to it and reaches out,
   - clamps one hand around it and lifts it up to head height (creeper AI, gravity and fuse are frozen, so it can't explode),
   - punches it three times with the other hand, slams it into the ground and celebrates.

The Creepy Cat is harmless to players. Entity id: `mystery_cat:creepy_cat`.

## Build

Requires JDK 21.

```
gradle build        # or ./gradlew build if you generate a wrapper: gradle wrapper
```

The jar lands in `build/libs/mystery-cat-1.0.0.jar`. Put it in `mods/` together with Fabric API.

If Gradle complains about versions, open https://fabricmc.net/develop, pick 1.21.10, and copy the
`yarn_mappings`, `loader_version`, `fabric_version` (and Loom version in `build.gradle`) into
`gradle.properties` / `build.gradle`.

## Layout

- `src/main/java/.../MysteryCatMod.java` - registers the entity + egg, runs the cat -> creepy cat transformation
- `src/main/java/.../entity/CreepyCatEntity.java` - the mob
- `src/main/java/.../entity/GrabCreeperGoal.java` - approach / lift / punch behaviour
- `src/client/java/.../client/` - model (2 legs, 2 arms, ears, tail), renderer, render state
- `src/main/resources/assets/mystery_cat/` - lang, item model, 11 textures, egg icon
- `tools/gen_textures.py` - regenerates the textures (`python3 tools/gen_textures.py src/main/resources`)

## Tweaks

- Transformation delay: `TRANSFORM_TICKS` in `MysteryCatMod`
- Search range / lift speed / punch timing: constants at the top of `GrabCreeperGoal`
- Health/speed: `createCreepyCatAttributes()` in `CreepyCatEntity`
