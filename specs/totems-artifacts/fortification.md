<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of Fortification (`fortification/Fortification`, `mixin/ServerExplosionMixin`, `compat/FortificationBeaconPayload`)

Part of the [Bubba's Totems & Artifacts spec](README.md).

- **Held:** explosions break **no block within 8 blocks** (`FORTIFY_RADIUS`) of anyone holding one.
- **In a beacon (any pyramid):** no explosion breaks blocks anywhere in the beacon's area.
- **As a statue:** no explosion breaks blocks within the statue radius.
- **Explosion block damage only:** the hook filters the explosion's own list of blocks to break, right where `ServerExplosion.explode` works it out. So the explosion still bangs, hurts and knocks back, blocks outside the protected zone still break, and explosion-lit fire (ghast fireballs, beds) doesn't start on protected blocks. The **mobGriefing rule is never touched** (owner: it would stop villager farming). Wind charges (which only press buttons and open doors) are left alone.
- **Cost:** one entity box query per explosion; nothing when no holder or area is near.
- **Feedback** when it saved blocks: a dull shield-block clang and a few wax-on glints at the blast.
- **Limitation:** item frames, paintings and armor stands are entities and still get hurt by the blast.
- Screen line: "Prevents explosions from breaking blocks".
- **Prior art:** no Modrinth hit for explosion-protection items on 26.3; anti-creeper-grief mods change the mobGriefing rule or the explosion type, which the owner ruled out. Hand-rolled (one injection).
