package dev.pswg;

import dev.pswg.plate.PlateMeal;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public final class GalaxiesConfig
{
	private static final ModConfigSpec.Builder CLIENT = new ModConfigSpec.Builder();
	private static final ModConfigSpec.Builder SERVER = new ModConfigSpec.Builder();

	public static final ModConfigSpec.BooleanValue SHIP_ROLL_PRIORITY = CLIENT
			.comment("Use the mouse for roll by default. Hold the ship roll key to switch between yaw and roll.")
			.define("input.shipRollPriority", false);
	public static final ModConfigSpec.DoubleValue SHIP_CAMERA_STIFFNESS = CLIENT
			.comment("How quickly the third-person camera follows a ship's turns.")
			.defineInRange("view.shipCameraStiffness", 0.4, 0.1, 1.0);
	public static final ModConfigSpec.DoubleValue SHIP_CAMERA_BASE_DISTANCE = CLIENT
			.comment("Multiplier for the resting third-person ship camera distance.")
			.defineInRange("view.shipCameraBaseDistance", 1.0, 0.1, 10.0);
	public static final ModConfigSpec.DoubleValue SHIP_CAMERA_SPEED_DISTANCE = CLIENT
			.comment("Multiplier for the extra third-person ship camera distance at speed.")
			.defineInRange("view.shipCameraSpeedDistance", 1.0, 0.1, 10.0);
	public static final ModConfigSpec.BooleanValue ENABLE_SCREEN_SHAKE = CLIENT
			.comment("Enable the camera shake effect when firing a blaster.")
			.define("view.enableScreenShake", true);
	public static final ModConfigSpec.BooleanValue FORCE_FIRST_PERSON_ADS = CLIENT
			.comment("Switch to first person when aiming a blaster.")
			.define("view.forceFirstPersonAds", true);
	public static final ModConfigSpec.IntValue LIGHTSABER_SHADER_BRIGHTNESS = CLIENT
			.comment("Maximum light an ignited lightsaber emits with Iris shaders.")
			.defineInRange("view.lightsaberShaderBrightness", 11, 0, 15);
	public static final ModConfigSpec.BooleanValue IMPROVED_SHADER_ENERGY = CLIENT
			.comment("Use the advanced energy glow settings when an Iris shader pack is active.")
			.define("view.improvedShaderEnergy", true);
	public static final ModConfigSpec.IntValue ENERGY_MIN_GLOW_LAYER = CLIENT
			.comment("First energy glow layer with Iris shaders. Layer zero is the core.")
			.defineInRange("viewAdvanced.energyMinGlowLayer", 1, 0, 14);
	public static final ModConfigSpec.IntValue ENERGY_MAX_GLOW_LAYER = CLIENT
			.comment("Last energy glow layer with Iris shaders. The first layer takes precedence if the bounds cross.")
			.defineInRange("viewAdvanced.energyMaxGlowLayer", 6, 0, 14);
	public static final ModConfigSpec.DoubleValue ENERGY_GRADIENT_OFFSET = CLIENT
			.comment("Starting offset of the energy glow color gradient with Iris shaders.")
			.defineInRange("viewAdvanced.energyGradientOffset", 3.0, -60.0, 60.0);
	public static final ModConfigSpec.DoubleValue ENERGY_LAYER_THICKNESS_SCALAR = CLIENT
			.comment("Energy glow layer thickness multiplier with Iris shaders.")
			.defineInRange("viewAdvanced.energyLayerThicknessScalar", 0.0, 0.0, 10.0);
	public static final ModConfigSpec.BooleanValue SHOW_CHARACTER_CUSTOMIZE_TIP = CLIENT
			.comment("Show the character customization key on the next world join. Resets after displaying the tip.")
			.define("client.showCharacterCustomizeTip", true);
	public static final ModConfigSpec.BooleanValue DISABLE_UPDATE_CHECK = CLIENT
			.comment("Skip the NeoForge port's GitHub release check. Takes effect on game restart.")
			.gameRestart().define("disableUpdateCheck", false);
	public static final ModConfigSpec.ConfigValue<List<Integer>> BINOCULAR_MAGNIFICATIONS = CLIENT
			.comment("Electrobinocular zoom steps, in strictly increasing order. Values are magnification factors from 1 to 32.")
			.define("electrobinoculars.magnifications", List.of(2, 3, 4, 6, 8, 10), GalaxiesConfig::validMagnifications);
	public static final ModConfigSpec.IntValue BINOCULAR_DEFAULT_MAGNIFICATION = CLIENT
			.comment("Initial electrobinocular magnification. Uses the closest configured step.")
			.defineInRange("electrobinoculars.defaultMagnification", 4, 1, 32);
	public static final ModConfigSpec.IntValue SONIC_MUFFLE_TICKS = CLIENT
			.comment("How many ticks the Sonic Imploder muffles audio. Set to 0 to disable the local effect.")
			.defineInRange("sonicImploder.muffleTicks", 50, 0, 1200);
	public static final ModConfigSpec.IntValue SONIC_MUFFLE_FADE_TICKS = CLIENT
			.comment("Length of the Sonic Imploder audio fade in and out, in ticks.")
			.defineInRange("sonicImploder.muffleFadeTicks", 10, 1, 100);
	public static final ModConfigSpec.DoubleValue SONIC_MUFFLE_VOLUME = CLIENT
			.comment("Volume multiplier at full Sonic Imploder dampening.")
			.defineInRange("sonicImploder.muffledVolume", 0.01, 0.0, 1.0);

	public static final ModConfigSpec.IntValue VEHICLE_PERMISSION_LEVEL = SERVER
			.comment("Minimum operator permission level required to board and pilot a PSWG vehicle.")
			.defineInRange("server.vehiclePermissionLevel", 0, 0, 4);
	public static final ModConfigSpec.BooleanValue ALLOW_BLASTER_NONLIVING_DAMAGE = SERVER
			.comment("Allow blaster bolts to damage nonliving entities, including armor stands and item frames.")
			.define("server.allowBlasterNonlivingDamage", false);
	public static final ModConfigSpec.BooleanValue ALLOW_COMPLEX_COLLISIONS = SERVER
			.comment("Use the additional PSWG hull collision checks on supported vehicles.")
			.define("server.allowComplexCollisions", true);
	public static final ModConfigSpec.BooleanValue ALLOW_DESTRUCTION = SERVER
			.comment("Allow PSWG weapon and explosive effects to break, damage, or transform blocks.")
			.define("server.allowDestruction", true);
	public static final ModConfigSpec.IntValue SONIC_FUSE_TICKS = SERVER
			.comment("Sonic Imploder fuse in ticks.")
			.defineInRange("sonicImploder.fuseTicks", 50, 1, 1200);
	public static final ModConfigSpec.DoubleValue SONIC_BLAST_POWER = SERVER
			.comment("Sonic Imploder explosion power. The blast always leaves blocks intact.")
			.defineInRange("sonicImploder.blastPower", 2.0, 0.0, 16.0);
	public static final ModConfigSpec.DoubleValue SONIC_MUFFLE_RADIUS = SERVER
			.comment("Distance in blocks at which a Sonic Imploder muffles audio. Set to 0 to disable.")
			.defineInRange("sonicImploder.muffleRadius", 24.0, 0.0, 128.0);
	public static final ModConfigSpec.IntValue BACTA_FUSE_TICKS = SERVER
			.comment("Bacta Bomb fuse in ticks.")
			.defineInRange("bactaBomb.fuseTicks", 50, 1, 1200);
	public static final ModConfigSpec.IntValue BACTA_FOG_TICKS = SERVER
			.comment("Lifetime of Bacta Bomb fog in ticks.")
			.defineInRange("bactaBomb.fogTicks", 200, 1, 1200);
	public static final ModConfigSpec.IntValue BACTA_FOG_RADIUS = SERVER
			.comment("Maximum distance in blocks that Bacta Bomb fog spreads along the ground.")
			.defineInRange("bactaBomb.fogRadius", 4, 1, 8);
	public static final ModConfigSpec.DoubleValue BACTA_HEAL_PER_SECOND = SERVER
			.comment("Health points restored by Bacta Bomb fog per second. Two points equal one heart.")
			.defineInRange("bactaBomb.healPerSecond", 2.0, 0.0, 20.0);
	public static final ModConfigSpec.IntValue CRYOBAN_FUSE_TICKS = SERVER
			.comment("CryoBan grenade fuse in ticks.")
			.defineInRange("cryoban.fuseTicks", 60, 1, 1200);
	public static final ModConfigSpec.DoubleValue CRYOBAN_RADIUS = SERVER
			.comment("Base freezing radius of a CryoBan grenade in blocks. Clusters can reach farther.")
			.defineInRange("cryoban.freezeRadius", 4.0, 1.0, 12.0);
	public static final ModConfigSpec.IntValue CRYOBAN_EXTRA_FREEZE_TICKS = SERVER
			.comment("Extra frozen ticks applied above the target's freezing threshold.")
			.defineInRange("cryoban.extraFreezeTicks", 40, 0, 140);
	public static final ModConfigSpec.IntValue CRYOBAN_SLOWNESS_TICKS = SERVER
			.comment("CryoBan Slowness II duration in ticks. Set to 0 to disable the status effect.")
			.defineInRange("cryoban.slownessTicks", 100, 0, 1200);
	public static final ModConfigSpec.IntValue PLATE_CAPACITY = SERVER
			.comment("Maximum occupancy when adding food to a plate. Existing servings can still be removed and eaten.")
			.defineInRange("plates.capacity", PlateMeal.CAPACITY, 1, PlateMeal.CAPACITY);

	private static final ModConfigSpec CLIENT_SPEC = CLIENT.build();
	private static final ModConfigSpec SERVER_SPEC = SERVER.build();

	static void register(ModContainer container)
	{
		container.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
		container.registerConfig(ModConfig.Type.SERVER, SERVER_SPEC);
	}

	public static <T> T clientValue(ModConfigSpec.ConfigValue<T> value)
	{
		return CLIENT_SPEC.isLoaded() ? value.get() : value.getDefault();
	}

	public static <T> T serverValue(ModConfigSpec.ConfigValue<T> value)
	{
		// Entity and item previews can use the default before joining a world.
		return SERVER_SPEC.isLoaded() ? value.get() : value.getDefault();
	}

	private static boolean validMagnifications(Object value)
	{
		if (!(value instanceof List<?> steps) || steps.isEmpty())
			return false;
		int previous = 0;
		for (var step : steps)
		{
			if (!(step instanceof Integer magnification) || magnification <= previous || magnification > 32)
				return false;
			previous = magnification;
		}
		return true;
	}

	private GalaxiesConfig() {}
}
