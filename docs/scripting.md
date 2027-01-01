# Scripting

MicroFX gives ModJS **client scripts** and startup scripts a global called `MicroFX`. ModJS is optional.

## Example

`client_scripts/microfx.js`:

```js
// Sticks burn like torches, and enchanted books are left plain.
MicroFX.setItemEffect('minecraft:stick', 'item_fire')
MicroFX.setItemEffect('minecraft:enchanted_book', 'none')

// No dust above the clouds.
MicroFX.on('ground_dust', function (event) { return event.y < 192 })

MicroFX.setEnabled('cave_dust', false)
```

## Reference

| Call | What it does |
| --- | --- |
| `effects()` | The effects that can be switched. |
| `setEnabled(effect, on)` | Switches an effect over the player's setting until the scripts reload. Nothing is saved. |
| `on(effect, function (event))` | Runs before `ground_dust`, `redstone_sparks` or `directional_debris` plays. Return `false` to stop it. The event has `effect`, `x`, `y`, `z`. |
| `itemStyles()` | The effects an item can be given. |
| `setItemEffect(item, style)` | Gives an item (`namespace:path`) a style, or `none`. |
| `clearItemEffect(item)` | Takes that back. |
| `itemEffect(item)` | What a script set, or null. |
| `liveParticles()` | World effect particles alive right now. |

Unknown names return `false` and are logged. A listener that throws is logged and ignored. Reloading scripts drops what they set.

## KubeJS

Where KubeJS is installed, MicroFX writes `kubejs/client_scripts/microfx.js` once, which puts the same calls in `global.MicroFX`.

## Item tags

Data packs and mods can also give items effects with the tags `microfx:aura/<style>`.
