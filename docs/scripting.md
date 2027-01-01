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
| `isEnabled(effect)` | Whether an effect is on now; false before the settings load. |
| `effectOf(item)` | The style an item shows, or null. Without a world it only knows what scripts set. |
| `reset()` | Drops what this script type set. |
| `setEnabled(effect, on)` | Switches an effect over the player's setting until the scripts reload. Nothing is saved. |
| `on(effect, function (event))` | Runs before `ground_dust`, `redstone_sparks`, `water_foam`, `cave_dust`, `waterfall_mist` or `directional_debris` plays. Return `false` to stop it. The event has `effect`, `x`, `y`, `z`. Cave dust asks once a tick with your position; the others ask where the effect is about to play. |
| `itemStyles()` | The effects an item can be given. |
| `setItemEffect(item, style)` | Gives an item (`namespace:path`) a style, or `none`. |
| `clearItemEffect(item)` | Takes that back. |
| `itemEffect(item)` | What a script set, or null. |
| `liveParticles()` | World effect particles alive right now. |

Unknown names return `false` and are logged. A listener that throws is logged and removed. A client script wins over a startup script. Reloading scripts drops what they set.

## KubeJS

Where KubeJS is installed, MicroFX writes `kubejs/client_scripts/microfx.js` once, which puts the same calls in `global.MicroFX`.

## Item tags

Data packs and mods can also give items effects with the tags `microfx:aura/<style>`.

## Types

`docs/microfx.d.ts` describes the global for editors. Copy it into the `probe` folder that `/modjs dump` fills.

There is no event for item effects: they are drawn every frame, so scripts choose them with `setItemEffect` instead.
