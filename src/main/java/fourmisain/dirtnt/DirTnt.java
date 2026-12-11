package fourmisain.dirtnt;

import com.mojang.serialization.MapCodec;
import fourmisain.dirtnt.block.DirtTntBlock;
import fourmisain.dirtnt.config.DirTntConfig;
import fourmisain.dirtnt.config.GsonConfigHelper;
import fourmisain.dirtnt.entity.PrimedDirtTnt;
import fourmisain.dirtnt.mixin.BlocksAccessor;
import fourmisain.dirtnt.mixin.FireBlockAccessor;
import fourmisain.dirtnt.mixin.ItemsAccessor;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class DirTnt implements ModInitializer {
	public static final String MOD_ID = "dirtnt";
	public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

	public static final Set<Identifier> DIRT_TYPES = new LinkedHashSet<>();

	// used to override TntBlock.primeTnt() behavior
	public static Identifier dirtyOverride = null;

	public static final Map<Identifier, DirtTntBlock> BLOCK_MAP = new HashMap<>();
	public static final Map<Identifier, Item> ITEM_MAP = new HashMap<>();
	public static final Map<Identifier, EntityType<PrimedDirtTnt>> ENTITY_TYPE_MAP = new HashMap<>();

	public static final Identifier DIRT_TNT_DISPENSE_BEHAVIOR_TYPE_ID = DirTnt.id("spawn_dirt_tnt");

	public static Identifier id(String id) {
		return Identifier.fromNamespaceAndPath(MOD_ID, id);
	}

	/** Block and Item ID */
	public static Identifier getDirtTntBlockId(Identifier dirtType) {
		String namespace = dirtType.getNamespace();

		if (namespace.equals("minecraft")) {
			return DirTnt.id(String.format("%s_tnt", dirtType.getPath()));
		} else {
			// to prevent most name collisions
			return DirTnt.id(String.format("%s_%s_tnt", namespace, dirtType.getPath()));
		}
	}

	public static void loadConfig() {
		DirTntConfig config = new DirTntConfig(); // load defaults

		GsonConfigHelper configHelper = new GsonConfigHelper(MOD_ID);
		if (configHelper.exists()) {
			// load config
			try {
				config = configHelper.load(DirTntConfig.class);
			} catch (IOException e) {
				LOGGER.error("couldn't load config", e);
			}
		} else {
			// save defaults
			try {
				configHelper.save(config);
			} catch (IOException e) {
				LOGGER.error("couldn't save config", e);
			}
		}

		// apply config
		DIRT_TYPES.clear();
		DIRT_TYPES.addAll(config.dirtTypes);
		if (config.enableAll) DIRT_TYPES.addAll(BuiltInRegistries.BLOCK.keySet()); // experimental option
	}

	@Override
	public void onInitialize() {
		loadConfig();

		FireBlockAccessor fireBlock = (FireBlockAccessor)Blocks.FIRE;

		for (Identifier dirtType : DIRT_TYPES) {
			Identifier id = getDirtTntBlockId(dirtType);

			// register dirt tnt
			var blockItemId = BlockItemId.create(id, id);

			var block = (DirtTntBlock) BlocksAccessor.invokeRegister(blockItemId.block(), p -> new DirtTntBlock(p, dirtType), DirtTntBlock.getDefaultProperties());
			var item = ItemsAccessor.invokeRegisterBlock(blockItemId, block, new Item.Properties().dispensed(ResourceKey.create(Registries.DISPENSE_BEHAVIOR, id)));
			var entityType = Registry.register(BuiltInRegistries.ENTITY_TYPE, id, createDirtTntEntityType(dirtType, id));
			BLOCK_MAP.put(dirtType, block);
			ITEM_MAP.put(dirtType, item);
			ENTITY_TYPE_MAP.put(dirtType, entityType);

			fireBlock.invokeSetFlammable(block, 15, 100);
		}

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(entries -> {
			for (Identifier dirtType : DIRT_TYPES) {
				entries.accept(ITEM_MAP.get(dirtType));
			}
		});
	}

	public static class SpawnDirTntDispenseBehavior implements DispenseBehavior {
		public static final SpawnDirTntDispenseBehavior INSTANCE = new SpawnDirTntDispenseBehavior();
		public static final MapCodec<SpawnDirTntDispenseBehavior> MAP_CODEC = MapCodec.unit(INSTANCE);

		@Override
		public DispenseBehavior.DispenseResult execute(final BlockSource source, final ItemStack dispensed) {
			if (!(dispensed.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof Dirtable dirtable))
				throw new AssertionError("dispensed item stack isn't dirtable");

			Identifier dirtType = dirtable.getDirtType();
			ServerLevel level = source.level();
			BlockPos target = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
			PrimedDirtTnt tnt = new PrimedDirtTnt(dirtType, level, target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
			level.addFreshEntity(tnt);
			level.playSound(null, tnt.getX(), tnt.getY(), tnt.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS);
			level.gameEvent(null, GameEvent.ENTITY_PLACE, target);

			dispensed.shrink(1);
			return DispenseBehavior.DispenseResult.success(dispensed);
		}

		@Override
		public MapCodec<SpawnDirTntDispenseBehavior> codec() {
			return MAP_CODEC;
		}
	}

	private EntityType<PrimedDirtTnt> createDirtTntEntityType(Identifier dirtType, Identifier id) {
		return EntityType.Builder.<PrimedDirtTnt>of((entityType, level) -> new PrimedDirtTnt(dirtType, entityType, level), MobCategory.MISC)
			.noLootTable()
			.fireImmune()
			.sized(0.98F, 0.98F)
			.eyeHeight(0.15F)
			.clientTrackingRange(10)
			.updateInterval(10)
			.build(ResourceKey.create(Registries.ENTITY_TYPE, id));
	}

	public static String getRecipeJson(Identifier dirtType, Identifier itemId) {
		return """
			{
			  "type": "minecraft:crafting_shaped",
			  "category": "redstone",
			  "pattern": [
			    "###",
			    "#X#",
			    "###"
			  ],
			  "key": {
			    "#": "%s",
			    "X": "minecraft:tnt"
			  },
			  "result": {
			    "count": 1,
			    "id": "%s"
			  }
			}
			""".formatted(dirtType, itemId);
	}

	public static String getLootTableJson(Identifier blockId) {
		return """
			{
			  "type": "minecraft:block",
			  "pools": [
			    {
			      "condition": {
			        "type": "minecraft:survives_explosion"
			      },
			      "entries": [
			        {
			          "type": "minecraft:item",
			          "condition": {
			            "type": "minecraft:match_block",
			            "blocks": "%s",
			            "state": {
			              "unstable": "false"
			            }
			          },
			          "name": "%s"
			        }
			      ],
			      "rolls": 1
			    }
			  ],
			  "random_sequence": "minecraft:blocks/tnt"
			}
			""".formatted(blockId, blockId);
	}

	public static String getDispenseBehaviorJson() {
		return """
			[
			  {
			    "type": "minecraft:equip_sulfur_cube"
			  },
			  {
			    "type": "%s"
			  }
			]
			""".formatted(DIRT_TNT_DISPENSE_BEHAVIOR_TYPE_ID);
	}
}
