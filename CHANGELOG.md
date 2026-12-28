# Changelog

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

### New
- Feasts: serve the portions of every Farmer's Delight feast by hand.
- Pies and cakes: draw your knife along the line and cut slices by hand.
- A recipe book at the baking mat: one click lays the ingredients on the mat.
- Each station can be switched off in the settings.

### Changed
- Baking mat: written new. You see what you will get and how many rolls are left.
- Needs Diegesis 1.0.0-beta.28, Hands-On Delight 1.9.1 and Farmer's Delight 1.3.4, or newer. Later versions of these mods are no longer
  locked out.
- The mod has a new id (`second_course`).

### On Minecraft 1.20.1 (Forge)
- The settings are kept in each world: `serverconfig/second_course-server.toml` in the world's folder.
  After a change on a running server, players must join again.
- The settings screen is our own, because Forge has none.

### Known limits
- Cakes of other mods, candle cakes and Ube's Delight's own feasts keep their normal use.
- If a hopper pulls half-rolled dough out of the baking mat, the mat may take nothing until you break it and place it again.
