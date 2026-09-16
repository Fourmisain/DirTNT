package fourmisain.dirtnt.util;

import fourmisain.dirtnt.DirTnt;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.Set;

public class DummyPackResources implements PackResources {
	@Override
	public @Nullable IoSupplier<InputStream> getResource(PackType type, Identifier location) {
		return null;
	}

	@Override
	public void listResources(PackType type, String namespace, String directory, ResourceOutput output) {

	}

	@Override
	public Set<String> getNamespaces(PackType type) {
		return Set.of();
	}

	@Override
	public PackLocationInfo location() {
		return new PackLocationInfo(DirTnt.MOD_ID, Component.literal(DirTnt.MOD_ID), PackSource.BUILT_IN, Optional.empty());
	}

	@Override
	public @Nullable IoSupplier<InputStream> getRootResource(String... path) {
		return null;
	}

	@Override
	public @Nullable <T> T getMetadataSection(MetadataSectionType<T> metadataSerializer) throws IOException {
		return null;
	}

	@Override
	public void close() {

	}
}
