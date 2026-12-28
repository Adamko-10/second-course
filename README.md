# Hands-On Delight Addition: Second Course

💬 Join my Discord server for leaks and news about my mods: https://discord.gg/9QCUsCKyFf

Hands-On Delight lets you cook by hand. Second Course is what comes after: you serve by hand.

## What you can do

**Serve a feast.** Right click a feast (roast chicken, stuffed pumpkin, honey glazed ham, shepherd's pie, gleaming salad, rice roll
medley, and the feasts of addons that are built the same way) with an empty hand or with a bowl.
- Click the dish to fill a bowl. The bowl comes from your hand or your inventory. Rice rolls need no bowl.
- Shift + click fills as many bowls as you have.
- A row of small pictures shows how many portions are left.
- When the dish is empty, one more click clears it away.

**Cut a pie or a cake.** Right click it with a knife in your hand, or with an empty hand and a knife in your inventory.
- Hold the left button and draw the knife along the dashed line. Or just click, and the knife cuts by itself.
- The last slice needs no cut: click to take it.
- Right click eats a slice, if you are hungry.
- Works with all pies built on Farmer's Delight's pies (such as the quiche of Ramadan Delight), and with the vanilla cake (without candles).

**Roll dough on the baking mat** (only with Ube's Delight). Newer versions of Hands-On Delight bring their own station for the mat; then
that one is used and ours steps aside. The dough recipes below work on both. With ours, right click the mat with an empty hand, a rolling pin or an ingredient.
- Drag ingredients from the bottom of the screen onto the mat, or Shift + click them.
- Hold the left button and drag up or down to roll. A short click is one roll.
- Right click takes the last ingredient back.
- The small pins at the side show how many rolls are left. The recipe book is on the left.

**More to do with other mods** (each is optional)
- [Rice Delight](https://www.curseforge.com/minecraft/mc-mods/rice-delight): its rolling pin works on the baking mat, and wheat dough rolls out into a tortilla wrap.
- [New Year's Delight](https://www.curseforge.com/minecraft/mc-mods/new-years-delight-a-farmers-delight-add-on): knead soba dough on the baking mat.
- [Ramadan Delight](https://www.curseforge.com/minecraft/mc-mods/ramadan-delight): serve bourek, knafeh and maqluba, cut the quiche, and roll bourek sheets on the baking mat.
- [Gobber Delight](https://www.curseforge.com/minecraft/mc-mods/gobber-delight-a-farmers-delight-add-on): cut the three gooey pies.
- [Undergarden Delight](https://www.curseforge.com/minecraft/mc-mods/undergarden-delight): cut its pies and serve the stuffed gloomgourd.
- [Cheese Delight](https://www.curseforge.com/minecraft/mc-mods/cheese-delight-add-on-for-farmers-delight): cut the cheese wheels and the pizza. They can't be eaten from the dish.
- [Roll Delight](https://www.curseforge.com/minecraft/mc-mods/roll-delight): take the pieces from both roll medleys by hand.
- [Christmas Delight](https://www.curseforge.com/minecraft/mc-mods/christmas-delight): knead gingerbread dough on the baking mat.
- [French Delight](https://www.curseforge.com/minecraft/mc-mods/french-delight): knead croissant and baguette dough on the baking mat.

Sneak, or hold something else, and every block works as it always did.

## What you need

NeoForge 1.21.1, [Farmer's Delight](https://www.curseforge.com/minecraft/mc-mods/farmers-delight) 1.3.4 or newer,
Hands-On Delight 1.10.1 or newer and Diegesis 1.0.0-beta.28 or newer. Ube's Delight 0.4.15 or newer is optional.
In multiplayer the server and all players need the mod.

If you had the old Second Course (0.1.0), remove its file first.

## Settings

Each station can be switched off: `mat`, `feast` and `slice` in `second_course-server.toml`, or in the game with Mods > Second Course >
Config while you are in a world. The server's settings count for everybody. If you change them while a dedicated server runs, players
who are already on it have to join again: until then a station that was switched off does nothing for them.

## For pack makers

Cakes of other mods do not open by themselves. If a knife cuts such a cake into slices, add the block to the block tag
`second_course:sliceable`.

## For developers

- `src/main`: the mod. One package per station: `mat`, `feast`, `slice` (both sides) and `client.mat`, `client.feast`,
  `client.slice`. Only the mat packages may name classes of Ube's Delight, and they are only loaded when it is installed.
- `src/gametest`: automatic server tests (`gradlew runGameTestServer`, with `-PwithoutUbes` without Ube's Delight, and with
  `-PwithoutAddons` without the addons above; also with `-PnewHandsOn`, a Hands-On
  Delight that has its own baking mat).
- `src/shots`: a scripted client that plays every station and saves pictures in `run/shots/screenshots` (`gradlew runShots`).
- Neither of the last two is in the released jar.

MIT licence. The foods, tools and mats belong to their own mods; Second Course only shows them.
