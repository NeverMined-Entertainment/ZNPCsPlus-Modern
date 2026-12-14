package lol.pyr.znpcsplus.hologram;

import com.github.retrooper.packetevents.protocol.item.ItemStack;
import io.github.blackbaroness.znpcplusmodern.MiniMessageProvider;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import lol.pyr.znpcsplus.api.hologram.Hologram;
import lol.pyr.znpcsplus.config.ConfigManager;
import lol.pyr.znpcsplus.entity.EntityPropertyRegistryImpl;
import lol.pyr.znpcsplus.packets.PacketFactory;
import lol.pyr.znpcsplus.util.NpcLocation;
import lol.pyr.znpcsplus.util.Viewable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class HologramImpl extends Viewable implements Hologram {
    private final ConfigManager configManager;
    private final PacketFactory packetFactory;
    private final LegacyComponentSerializer textSerializer;
    private final EntityPropertyRegistryImpl propertyRegistry;

    private double offset = 0.0;
    private long refreshDelay = -1;
    private long lastRefresh = System.currentTimeMillis();
    private NpcLocation location;
    private final List<HologramLine<?>> lines = new ArrayList<>();

    public HologramImpl(EntityPropertyRegistryImpl propertyRegistry, ConfigManager configManager, PacketFactory packetFactory, LegacyComponentSerializer textSerializer, NpcLocation location) {
        this.propertyRegistry = propertyRegistry;
        this.configManager = configManager;
        this.packetFactory = packetFactory;
        this.textSerializer = textSerializer;
        this.location = location;
    }

    public void addTextLineComponent(Component line) {
        synchronized (lines) {
            NpcLocation targetLocation = lineLocation(lines.size(), lines.size() + 1);
            HologramText newLine = new HologramText(this, propertyRegistry, packetFactory, targetLocation, line);
            lines.add(newLine);
            relocateLines();
            for (Player viewer : getViewers()) newLine.show(viewer);
        }
    }

    public void addTextLine(String line) {
        addTextLineComponent(deserializeText(line));
    }

    public void addItemLineStack(org.bukkit.inventory.ItemStack item) {
        addItemLinePEStack(SpigotConversionUtil.fromBukkitItemStack(item));
    }

    public void addItemLine(String serializedItem) {
        addItemLinePEStack(HologramItem.deserialize(serializedItem));
    }

    public void addItemLinePEStack(ItemStack item) {
        synchronized (lines) {
            NpcLocation targetLocation = lineLocation(lines.size(), lines.size() + 1);
            HologramItem newLine = new HologramItem(this, propertyRegistry, packetFactory, targetLocation, item);
            lines.add(newLine);
            relocateLines();
            for (Player viewer : getViewers()) newLine.show(viewer);
        }
    }

    @Override
    public void addLine(String line) {
        if (isItemLine(line)) {
            addItemLine(line.substring(5));
        } else {
            addTextLine(line);
        }
    }

    public Component getLineTextComponent(int index) {
        synchronized (lines) {
            return ((HologramText) lines.get(index)).getValue();
        }
    }

    @Override
    public String getLine(int index) {
        synchronized (lines) {
            HologramLine<?> line = lines.get(index);
            if (line instanceof HologramItem) {
                return ((HologramItem) line).serialize();
            } else {
                return textSerializer.serialize(((HologramText) line).getValue());
            }
        }
    }

    @Override
    public void removeLine(int index) {
        synchronized (lines) {
            HologramLine<?> line = lines.remove(index);
            for (Player viewer : getViewers()) line.hide(viewer);
            relocateLines();
        }
    }

    public List<HologramLine<?>> getLines() {
        synchronized (lines) {
            return Collections.unmodifiableList(new ArrayList<>(lines));
        }
    }

    @Override
    public void clearLines() {
        synchronized (lines) {
            UNSAFE_hideAll();
            lines.clear();
        }
    }

    public void insertTextLineComponent(int index, Component line) {
        synchronized (lines) {
            if (index < 0 || index > lines.size()) throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + lines.size());
            NpcLocation targetLocation = lineLocation(index, lines.size() + 1);
            HologramText newLine = new HologramText(this, propertyRegistry, packetFactory, targetLocation, line);
            lines.add(index, newLine);
            relocateLines();
            for (Player viewer : getViewers()) newLine.show(viewer);
        }
    }

    public void insertTextLine(int index, String line) {
        insertTextLineComponent(index, deserializeText(line));
    }

    public void insertItemLineStack(int index, org.bukkit.inventory.ItemStack item) {
        insertItemLinePEStack(index, SpigotConversionUtil.fromBukkitItemStack(item));
    }

    public void insertItemLinePEStack(int index, ItemStack item) {
        synchronized (lines) {
            if (index < 0 || index > lines.size()) throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + lines.size());
            NpcLocation targetLocation = lineLocation(index, lines.size() + 1);
            HologramItem newLine = new HologramItem(this, propertyRegistry, packetFactory, targetLocation, item);
            lines.add(index, newLine);
            relocateLines();
            for (Player viewer : getViewers()) newLine.show(viewer);
        }
    }

    public void insertItemLine(int index, String item) {
        insertItemLinePEStack(index, HologramItem.deserialize(item));
    }

    @Override
    public void insertLine(int index, String line) {
        if (isItemLine(line)) {
            insertItemLine(index, line.substring(5));
        } else {
            insertTextLine(index, line);
        }
    }

    public void setTextLineComponent(int index, Component line) {
        synchronized (lines) {
            HologramLine<?> existing = lines.get(index);
            NpcLocation targetLocation = lineLocation(index, lines.size());
            lines.set(index, updateOrReplaceTextLine(existing, line, targetLocation));
        }
    }

    public void setTextLine(int index, String line) {
        setTextLineComponent(index, deserializeText(line));
    }

    public void setItemLineStack(int index, org.bukkit.inventory.ItemStack item) {
        setItemLinePEStack(index, SpigotConversionUtil.fromBukkitItemStack(item));
    }

    public void setItemLine(int index, String serializedItem) {
        setItemLinePEStack(index, HologramItem.deserialize(serializedItem));
    }

    public void setItemLinePEStack(int index, ItemStack item) {
        synchronized (lines) {
            HologramLine<?> existing = lines.get(index);
            NpcLocation targetLocation = lineLocation(index, lines.size());
            lines.set(index, updateOrReplaceItemLine(existing, item, targetLocation));
        }
    }

    @Override
    public void setLine(int index, String line) {
        if (isItemLine(line)) {
            setItemLine(index, line.substring(5));
        } else {
            setTextLine(index, line);
        }
    }

    @Override
    public void setLines(List<String> newLines) {
        Objects.requireNonNull(newLines, "lines cannot be null");
        synchronized (lines) {
            int oldSize = lines.size();
            int newSize = newLines.size();
            int diff = oldSize - newSize;
            if (diff > 0) {
                for (int i = 0; i < diff; i++) {
                    HologramLine<?> removed = lines.get(i);
                    for (Player viewer : getViewers()) removed.hide(viewer);
                }
            }
            List<HologramLine<?>> updated = new ArrayList<>(newSize);
            // Match existing lines from the bottom up so each reused entity stays at its exact Y without teleporting
            for (int newIndex = 0; newIndex < newSize; newIndex++) {
                int oldIndex = newIndex + diff;
                HologramLine<?> existing = oldIndex >= 0 ? lines.get(oldIndex) : null;
                NpcLocation targetLocation = lineLocation(newIndex, newSize);
                updated.add(updateOrReplaceLine(existing, newLines.get(newIndex), targetLocation));
            }
            lines.clear();
            lines.addAll(updated);
        }
    }

    @Override
    public int lineCount() {
        synchronized (lines) {
            return lines.size();
        }
    }

    @Override
    protected CompletableFuture<Void> UNSAFE_show(Player player) {
        List<CompletableFuture<Void>> futures;
        synchronized (lines) {
            futures = new ArrayList<>(lines.size());
            for (HologramLine<?> line : lines) {
                futures.add(line.show(player));
            }
        }
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    @Override
    protected void UNSAFE_hide(Player player) {
        synchronized (lines) {
            for (HologramLine<?> line : lines) line.hide(player);
        }
    }

    @Override
    public long getRefreshDelay() {
        return refreshDelay;
    }

    @Override
    public void setRefreshDelay(long refreshDelay) {
        this.refreshDelay = refreshDelay;
    }

    public boolean shouldRefresh() {
        return refreshDelay != -1 && (System.currentTimeMillis() - lastRefresh) > refreshDelay;
    }

    public void refresh() {
        lastRefresh = System.currentTimeMillis();
        synchronized (lines) {
            for (HologramLine<?> line : lines) for (Player viewer : getViewers()) line.refreshMeta(viewer);
        }
    }

    public void setLocation(NpcLocation location) {
        synchronized (lines) {
            this.location = location;
            relocateLines();
        }
    }

    private void relocateLines() {
        final double lineSpacing = configManager.getConfig().lineSpacing();
        double height = location.getY() + (lines.size() - 1) * lineSpacing + getOffset();
        for (HologramLine<?> line : lines) {
            line.setLocation(location.withY(height));
            height -= lineSpacing;
        }
    }

    private NpcLocation lineLocation(int index, int totalLines) {
        double lineSpacing = configManager.getConfig().lineSpacing();
        double height = location.getY() + (totalLines - 1 - index) * lineSpacing + getOffset();
        return location.withY(height);
    }

    private Component deserializeText(String line) {
        Component component = line.contains("§") ? Component.text(line) : MiniMessageProvider.get().deserialize(line);
        return textSerializer.deserialize(textSerializer.serialize(component));
    }

    private boolean isItemLine(String line) {
        return line.toLowerCase().startsWith("item:");
    }

    private HologramLine<?> updateOrReplaceLine(HologramLine<?> existing, String rawLine, NpcLocation targetLocation) {
        if (isItemLine(rawLine)) {
            return updateOrReplaceItemLine(existing, HologramItem.deserialize(rawLine.substring(5)), targetLocation);
        }
        return updateOrReplaceTextLine(existing, deserializeText(rawLine), targetLocation);
    }

    private HologramLine<?> updateOrReplaceTextLine(HologramLine<?> existing, Component newText, NpcLocation targetLocation) {
        if (existing instanceof HologramText) {
            HologramText textLine = (HologramText) existing;
            boolean wasBlank = textLine.isBlank();
            boolean nowBlank = HologramText.isBlank(newText);
            if (wasBlank && nowBlank) {
                textLine.setLocation(targetLocation, false);
                return textLine;
            }
            if (wasBlank) {
                textLine.setLocation(targetLocation, false);
                textLine.setValue(newText);
                for (Player viewer : getViewers()) textLine.show(viewer);
                return textLine;
            }
            if (nowBlank) {
                for (Player viewer : getViewers()) textLine.hide(viewer);
                textLine.setValue(newText);
                textLine.setLocation(targetLocation, false);
                return textLine;
            }
            textLine.setLocation(targetLocation);
            if (!Objects.equals(textLine.getValue(), newText)) {
                textLine.setValue(newText);
                for (Player viewer : getViewers()) textLine.refreshMeta(viewer);
            }
            return textLine;
        }
        if (existing != null) {
            for (Player viewer : getViewers()) existing.hide(viewer);
        }
        HologramText newLine = new HologramText(this, propertyRegistry, packetFactory, targetLocation, newText);
        for (Player viewer : getViewers()) newLine.show(viewer);
        return newLine;
    }

    private HologramLine<?> updateOrReplaceItemLine(HologramLine<?> existing, ItemStack newItem, NpcLocation targetLocation) {
        if (existing instanceof HologramItem) {
            HologramItem itemLine = (HologramItem) existing;
            itemLine.setLocation(targetLocation);
            if (!Objects.equals(itemLine.getValue(), newItem)) {
                itemLine.setValue(newItem);
                for (Player viewer : getViewers()) itemLine.refreshMeta(viewer);
            }
            return itemLine;
        }
        if (existing != null) {
            for (Player viewer : getViewers()) existing.hide(viewer);
        }
        HologramItem newLine = new HologramItem(this, propertyRegistry, packetFactory, targetLocation, newItem);
        for (Player viewer : getViewers()) newLine.show(viewer);
        return newLine;
    }

    public void setOffset(double offset) {
        synchronized (lines) {
            this.offset = offset;
            relocateLines();
        }
    }

    public double getOffset() {
        return offset;
    }
}
