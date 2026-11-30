<!-- dte:A2,A1 -->

# Client sounds, toasts, chat, titles, client-side data and options

Part of [Client-side modding](README.md): scope, sources and the other parts are there.

## Sounds (client)

- Play UI sound: `mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f))` (overloads `forUI(SoundEvent|Holder<SoundEvent>, pitch[, volume])`, also `forMusic`, `forLocalAmbience`, `forAmbientAddition`, `forAmbientMood`, `forJukeboxSong`). `SoundManager#playDelayed(instance, ticks)`, `stop(instance)`, `stop(Identifier, SoundSource)`, `stop()`.
- Moving / looping sound: `extends AbstractTickableSoundInstance` (ctor `(SoundEvent, SoundSource, RandomSource)`; use `SoundInstance.createUnseededRandom()`), set `volume`, `pitch`, `looping`, `x/y/z`, override `tick()` and call `stop()` when done; `canStartSilent()`. (fabric-docs reference `sound/instance/CustomSoundInstance.java` matches 26.3 API.)
- Custom audio streams: implement `FabricSoundInstance#getAudioStream(SoundBufferLibrary, Identifier, boolean)` and use sound id `FabricSoundInstance.EMPTY_SOUND` (src: fapi:fabric-sound-api-v1, testmodClient `SineSound.java`).
- Sound events themselves (`sounds.json`, `SoundEvent` registration) are common/resource-pack topics.
- Headless/CI: OpenAL fails without an audio device ("Error starting SoundSystem. Turning off sounds"); the game continues fine, calls become no-ops.

## Toasts, chat, overlay messages, titles

- System toast: `SystemToast.add(mc.gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION, title, message)` or `addOrUpdate(...)`; custom id: `new SystemToast.SystemToastId()` (optionally with display time). Custom toast: implement `net.minecraft.client.gui.components.toasts.Toast` (`getWantedVisibility()`, `update(ToastManager, long fullyVisibleForMs)`, `extractRenderState(GuiGraphicsExtractor, Font, long)`, optional `width()/height()/getToken()/getSoundEvent()`), add with `mc.gui.toastManager().addToast(toast)`.
- Local chat line (not sent to server): `mc.gui.hud.getChat().addClientSystemMessage(Component)`; `mc.player.sendSystemMessage(Component)` (also local on the client), action bar: `mc.player.sendOverlayMessage(Component)` or `mc.gui.hud.setOverlayMessage(Component, boolean animate)`; titles: `mc.gui.hud.setTitle/setSubtitle/setTimes/clearTitles`.
- Send chat/command to server: `mc.player.connection.sendChat("hi")`, `mc.player.connection.sendCommand("time set day")` (no leading slash).
- Chat events (`ClientReceiveMessageEvents`, `ClientSendMessageEvents`) live in `fabric-message-api-v1` (client package) - not covered here in depth.
- Verified: `/demo 5` produced feedback `n=5`, the client system line and a toast in a gametest screenshot.

## Client-side data and options

- Vanilla options: `mc.options` (`Options`), values are `OptionInstance<T>`: `mc.options.guiScale().get()/set(...)`, `renderDistance()`, `cloudStatus()`, `preferredGraphicsBackend()` (`PreferredGraphicsApi.DEFAULT/OPENGL/VULKAN`), `getSoundSourceOptionInstance(SoundSource)`, key mappings `mc.options.keyUse`, `keyChat`, `keyInventory`, ... `mc.options.save()` writes `options.txt`. Mod key mappings are appended to `options.txt` automatically.
- Own config: write a file under `FabricLoader.getInstance().getConfigDir()` (plain JSON via Gson/Codec). There is no Fabric config API in Fabric API; common third-party choices are Cloth Config / YACL / ModMenu integration (separate mods).
- Sodium replaces the Video Settings screen; to add options there use Sodium's config API (see `rendering-sodium-iris.md`).
- Per-world client caches: `FabricLoader.getInstance().getGameDir()`; key by server address/world name yourself.
