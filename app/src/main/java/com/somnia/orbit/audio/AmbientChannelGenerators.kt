package com.somnia.orbit.audio

import com.somnia.orbit.domain.model.SoundChannelId

/**
 * Contract for a single procedurally synthesized stereo ambient sound layer.
 */
interface ChannelGenerator {
    /** Computes the next stereo audio frame into [out] without heap allocations. */
    fun renderNext(sampleRate: Int, out: StereoFrame)
}

/**
 * Factory creating isolated stateful DSP generators and spatial echo routing flags for all 24 channels.
 */
object ChannelGeneratorFactory {

    /** Reports whether [channelId] benefits from spatial ping-pong echo tail processing. */
    fun usesEchoTank(channelId: SoundChannelId): Boolean {
        return when (channelId) {
            SoundChannelId.CAVE_DRIPS,
            SoundChannelId.SINGING_BOWL,
            SoundChannelId.STARLIGHT_CHIME,
            SoundChannelId.ETHEREAL_PAD,
            SoundChannelId.FLUTE_MEDITATION -> true
            else -> false
        }
    }

    /** Creates a dedicated DSP [ChannelGenerator] instance for [channelId]. */
    fun create(channelId: SoundChannelId, seedOffset: Long): ChannelGenerator {
        val seed = 0x4A1B_0000_0000L + seedOffset * 9173L
        return when (channelId) {
            SoundChannelId.SOFT_RAIN -> SoftRainGenerator(seed)
            SoundChannelId.HEAVY_DOWNPOUR -> HeavyDownpourGenerator(seed)
            SoundChannelId.RAIN_ON_WINDOW -> RainOnWindowGenerator(seed)
            SoundChannelId.DISTANT_THUNDER -> DistantThunderGenerator(seed)
            SoundChannelId.PINE_WIND -> PineWindGenerator(seed)
            SoundChannelId.SNOW_BLIZZARD -> SnowBlizzardGenerator(seed)
            SoundChannelId.OCEAN_WAVES -> OceanWavesGenerator(seed)
            SoundChannelId.MOUNTAIN_BROOK -> MountainBrookGenerator(seed)
            SoundChannelId.WATERFALL_MIST -> WaterfallMistGenerator(seed)
            SoundChannelId.CAVE_DRIPS -> CaveDripsGenerator(seed)
            SoundChannelId.WARM_HEARTH -> WarmHearthGenerator(seed)
            SoundChannelId.NIGHT_CRICKETS -> NightCricketsGenerator(seed)
            SoundChannelId.POND_FROGS -> PondFrogsGenerator(seed)
            SoundChannelId.TRAIN_CABIN -> TrainCabinGenerator(seed)
            SoundChannelId.SPACESHIP_HUM -> SpaceshipHumGenerator(seed)
            SoundChannelId.LIBRARY_CLOCK -> LibraryClockGenerator(seed)
            SoundChannelId.CAT_PURR -> CatPurrGenerator(seed)
            SoundChannelId.COSMIC_PINK -> CosmicPinkGenerator(seed)
            SoundChannelId.DEEP_BROWN -> DeepBrownGenerator(seed)
            SoundChannelId.SINGING_BOWL -> SingingBowlGenerator(seed)
            SoundChannelId.BINAURAL_DELTA -> BinauralDeltaGenerator()
            SoundChannelId.STARLIGHT_CHIME -> StarlightChimeGenerator(seed)
            SoundChannelId.ETHEREAL_PAD -> EtherealPadGenerator()
            SoundChannelId.FLUTE_MEDITATION -> FluteMeditationGenerator(seed)
        }
    }
}
