# Changelog

## 1.2.0

### Changed
- Baking mat: newer versions of Hands-On Delight have their own station for the mat. Ours now steps aside for it, so the two no longer
  fight over the mat.

## 1.0.1

### Fixed
- The game no longer crashes when you right click a cake on a server that doesn't have Second Course.
- A machine right above a cake cuts it again.
- Recipe book at the baking mat: with a full inventory, ingredients that already lie on the mat are used instead of falling to the floor.
- Baking mat: a creative player no longer deletes ingredients another player laid there. They now also get back their own.
- Baking mat: with a full inventory in creative mode the finished food waits over the mat for room instead of vanishing.
- Baking mat: after `/reload` the recipe book, the result and the number of rolls are up to date.
- Feasts: the full bowl also leaves the dish on a slow connection.

## 1.0.0

Second Course is made new from the start.

### On Fabric 26.4 and 26.4.1
- The same as on NeoForge 1.21.1. The settings open from Mod Menu, if you have it; it is not needed.
- Needs Farmer's Delight Refabricated 26.4-3.6.32, Hands-On Delight 1.9.2, Diegesis 1.0.0-beta.29 and Fabric API 0.169.4, or newer.
- With Ube's Delight, 0.4.16 or newer.
- On a dedicated server with Ube's Delight 0.4.16, also install MidnightLib 1.10.1 or newer. The older one inside Ube's Delight stops the server from starting, with or without this mod.

### New
- Feasts: serve the portions of every Farmer's Delight feast by hand.
- Pies and cakes: draw your knife along the line and cut slices by hand.
- A recipe book at the baking mat: one click lays the ingredients on the mat.
- Each station can be switched off in the settings.

### Changed
- Baking mat: written new. You see what you will get and how many rolls are left.
- Later versions of the mods it needs are no longer locked out.
- The mod has a new id (`second_course`). Remove the old file (0.1.0) before you put this one in.

### Known limits
- Cakes of other mods, candle cakes and Ube's Delight's own feasts keep their normal use.
- If a hopper pulls half-rolled dough out of the baking mat, the mat may take nothing until you break it and place it again.
