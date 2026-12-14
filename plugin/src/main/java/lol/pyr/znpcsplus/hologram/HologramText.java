package lol.pyr.znpcsplus.hologram;

import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import lol.pyr.znpcsplus.api.entity.EntityProperty;
import lol.pyr.znpcsplus.entity.EntityPropertyRegistryImpl;
import lol.pyr.znpcsplus.packets.PacketFactory;
import lol.pyr.znpcsplus.util.NpcLocation;
import lol.pyr.znpcsplus.util.Viewable;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.concurrent.CompletableFuture;

public class HologramText extends HologramLine<Component> {

    private static final Component BLANK = Component.text("%blank%");

    public HologramText(Viewable viewable, EntityPropertyRegistryImpl propertyRegistry, PacketFactory packetFactory, NpcLocation location, Component text) {
        super(viewable, text, packetFactory, EntityTypes.ARMOR_STAND, location);
        addProperty(propertyRegistry.getByName("name"));
        addProperty(propertyRegistry.getByName("invisible"));
    }

    public boolean isBlank() {
        return isBlank(getValue());
    }

    public static boolean isBlank(Component component) {
        return BLANK.equals(component);
    }

    @Override
    public CompletableFuture<Void> show(Player player) {
        if (isBlank()) return CompletableFuture.completedFuture(null);
        return super.show(player);
    }

    @Override
    protected void hide(Player player) {
        if (isBlank()) return;
        super.hide(player);
    }

    @Override
    public void refreshMeta(Player player) {
        if (isBlank()) return;
        super.refreshMeta(player);
    }

    @Override
    public void setLocation(NpcLocation location) {
        super.setLocation(location, !isBlank());
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T> T getProperty(EntityProperty<T> key) {
        if (key.getName().equalsIgnoreCase("invisible")) return (T) Boolean.TRUE;
        if (key.getName().equalsIgnoreCase("name")) return (T) getValue();
        return super.getProperty(key);
    }

    @Override
    public boolean hasProperty(EntityProperty<?> key) {
        return key.getName().equalsIgnoreCase("name") || key.getName().equalsIgnoreCase("invisible");
    }
}
