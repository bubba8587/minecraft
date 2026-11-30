<!-- dte:A2,A1 -->

# Chat, UI, misc

Part of [Data-driven registries](README.md): scope, sources and the other parts are there.

## `chat_type`

`{chat: decoration, narration: decoration}`, decoration = `{translation_key, parameters: [sender|target|content], style?}`. Used by `say`, `msg`, `me`, `teammsg` and chat. The server sends the type, and the client formats it with its own language file.
```json
{ "chat": { "translation_key": "commands.message.display.incoming", "parameters": ["sender","content"], "style": { "color": "gray", "italic": true } },
  "narration": { "translation_key": "chat.type.text.narrate", "parameters": ["sender","content"] } }
```

## `dialog` (1.21.6+, `src: net/minecraft/server/dialog/`)

- Types: `notice{action?}`, `confirmation{yes, no}`, `multi_action{actions, columns?, exit_action?}`, `dialog_list{dialogs, columns?, button_width?, exit_action?}`, `server_links{columns?, button_width?, exit_action?}`.
- Common fields: `title`, `external_title?`, `can_close_with_escape?`, `pause?`, `after_action?` (`close|none|wait_for_response`), `body?` (`plain_message{contents,width?}` | `item{item, description?, show_decorations?, show_tooltip?, width?, height?}`), `inputs?` (`text`, `boolean`, `number_range`, `single_option`, each with `key`).
- Buttons: `{label, tooltip?, width?, action?}`. Actions are any static click event (`open_url`, `run_command`, ...), `dynamic/run_command{template}` with `$(key)` from inputs, or `dynamic/custom{id, additions?}`.
- Hooks: tags `tags/dialog/pause_screen_additions` and `tags/dialog/quick_actions`. Show one with `/dialog show` or the `show_dialog` click event.
```json
{ "type": "minecraft:notice", "title": "Welcome", "body": { "type": "minecraft:plain_message", "contents": "Hello!" },
  "action": { "label": "OK", "action": { "type": "minecraft:run_command", "command": "/trigger welcomed" } } }
```
The vanilla `dialog/*.json` files are only `dialog_list`/`server_links` menus. The notice example above is assembled from the codec fields (`NoticeDialog`, `ActionButton`, `CommonButtonData`, `body/PlainMessage`), and this nesting (with `label` as a text component) loads on the 26.3 server (refpack `dialog/welcome.json`). `pause` defaults to `true`, and `CommonDialogData` rejects a pausing dialog whose `after_action` does not unpause (`none`); `close` (the default) is fine.

## `trial_spawner` (`TrialSpawnerConfig`)

Fields: `spawn_range? total_mobs? simultaneous_mobs? total_mobs_added_per_player? simultaneous_mobs_added_per_player? ticks_between_spawn? spawn_potentials loot_tables_to_eject? items_to_drop_when_ominous?`. Spawner blocks reference configs by ID (`normal_config`/`ominous_config` in block entity data).
```json
{ "simultaneous_mobs": 1.0, "simultaneous_mobs_added_per_player": 0.5, "total_mobs": 2.0, "total_mobs_added_per_player": 1.0, "ticks_between_spawn": 20,
  "spawn_potentials": [ { "weight": 1, "data": { "entity": { "id": "minecraft:breeze" } } } ] }
```
(`jar: trial_spawner/trial_chamber/breeze/normal.json`; 28 vanilla files.)

## `test_environment` / `test_instance`

See `../datapacks/testing.md#game-tests-from-a-data-pack`.
```json
{ "type": "minecraft:all_of", "definitions": [] }
{ "type": "minecraft:function", "environment": "minecraft:default", "function": "minecraft:always_pass", "max_ticks": 1, "setup_ticks": 1, "required": false, "structure": "minecraft:empty" }
```
(`jar: test_environment/default.json`, `test_instance/always_pass.json`. For pack-only tests use `"type":"minecraft:block_based"`.)
