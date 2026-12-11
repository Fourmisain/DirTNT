package fourmisain.dirtnt.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Lifecycle;
import fourmisain.dirtnt.DirTnt;
import fourmisain.dirtnt.util.DummyPackResources;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

import static fourmisain.dirtnt.DirTnt.DIRT_TYPES;
import static fourmisain.dirtnt.DirTnt.getDirtTntBlockId;

@Mixin(ResourceManagerRegistryLoadTask.class)
public abstract class ResourceManagerRegistryLoadTaskMixin<T> extends RegistryLoadTask<T> {
	protected ResourceManagerRegistryLoadTaskMixin(RegistryDataLoader.RegistryData<T> data, Lifecycle lifecycle, Map<ResourceKey<?>, Exception> loadingErrors) {
		super(data, lifecycle, loadingErrors);
	}

	@ModifyExpressionValue(method = "lambda$load$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/FileToIdConverter;listMatchingResources(Lnet/minecraft/server/packs/resources/ResourceManager;)Ljava/util/Map;"))
	public Map<Identifier, Resource> addDummyLootTables(Map<Identifier, Resource> original) {
		if (registryKey().equals(Registries.LOOT_TABLE)) {
			for (Identifier dirtType : DIRT_TYPES) {
				Identifier id = getDirtTntBlockId(dirtType);
				Identifier path = DirTnt.id("loot_table/blocks/" + id.getPath() + ".json");

				original.put(path, new Resource(new DummyPackResources(), () -> new ByteArrayInputStream(DirTnt.getLootTableJson(id).getBytes(StandardCharsets.UTF_8))));
			}
		} else if (registryKey().equals(Registries.RECIPE)) {
			for (Identifier dirtType : DIRT_TYPES) {
				Optional<Item> dirt = BuiltInRegistries.ITEM.getOptional(dirtType);
				if (dirt.isEmpty() || dirt.get() == Items.AIR) { // not every block has an associated item (and air is not a valid crafting ingredient)
					DirTnt.LOGGER.warn("can't auto-gen recipe for dirt type {}", dirtType);
					continue;
				}

				Identifier id = getDirtTntBlockId(dirtType);
				Identifier path = DirTnt.id("recipe/" + id.getPath() + ".json");

				original.put(path, new Resource(new DummyPackResources(), () -> new ByteArrayInputStream(DirTnt.getRecipeJson(dirtType, id).getBytes(StandardCharsets.UTF_8))));
			}
		} else if (registryKey().equals(Registries.DISPENSE_BEHAVIOR)) {
			for (Identifier dirtType : DIRT_TYPES) {
				Identifier id = getDirtTntBlockId(dirtType);
				Identifier path = DirTnt.id("dispense_behavior/" + id.getPath() + ".json");

				original.put(path, new Resource(new DummyPackResources(), () -> new ByteArrayInputStream(DirTnt.getDispenseBehaviorJson().getBytes(StandardCharsets.UTF_8))));
			}
		}

		return original;
	}
}
