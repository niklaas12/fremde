package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Glanzelster (Wildnis, neutral, einzeln oder Paar). Verwandt mit der Aschkraehe, pluendert aber keine Felder: Sie sammelt
 * Glaenzendes vom Boden (Item-Tag {@code fremde:glaenzend}: Nuggets, Barren, Edelsteine, Werkzeuge) und traegt es mit sich.
 * Beim Tod faellt es heraus. Zahm (mit Samen, wie die Aschkraehe) bringt sie Glaenzendes mit statt Kleinkram.
 */
public class Glanzelster extends Aschkraehe
{
    public static final TagKey<Item> GLAENZEND = TagKey.create(Registries.ITEM, Fremde.id("glaenzend"));
    public static final ResourceKey<LootTable> MITBRINGSEL_ELSTER = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/elster_mitbringsel"));

    public Glanzelster(final EntityType<? extends Glanzelster> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FLYING_SPEED, 0.55).add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected ResourceKey<LootTable> mitbringselTabelle()
    {
        return MITBRINGSEL_ELSTER;
    }

    @Override
    protected boolean pluendert()
    {
        return false;
    }

    @Override
    public boolean sammelt(final ItemStack stack)
    {
        return stack.is(GLAENZEND);
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.ELSTER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.ELSTER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.ELSTER_TOD.get();
    }
}
