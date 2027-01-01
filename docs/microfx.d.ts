// Types for the MicroFX global. Copy into ModJS's probe folder (next to the files /modjs dump writes).

interface MicroFxEvent {
  readonly effect: string
  readonly x: number
  readonly y: number
  readonly z: number
}

declare const MicroFX: {
  effects(): string[]
  itemStyles(): string[]
  liveParticles(): number
  isEnabled(effect: string): boolean
  effectOf(item: string): string | null
  itemEffect(item: string): string | null
  setEnabled(effect: string, on: boolean): boolean
  setItemEffect(item: string, style: string): boolean
  clearItemEffect(item: string): boolean
  on(effect: string, listener: (event: MicroFxEvent) => boolean | void): boolean
  reset(): void
}
