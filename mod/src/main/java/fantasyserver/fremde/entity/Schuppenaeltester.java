package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Schuppenaeltester (verborgen, Ring 2; docs/fremde/12-drachen.md, Abschnitt 4). Er kommt nur, wenn Schupplinge ein Lager errichten
 * ({@link fantasyserver.fremde.drache.Lager#AELTESTER_CHANCE}), nie ueber den Spawner seltener Arten. Er sperrt deshalb auch keine Region
 * fuer andere seltene Arten (kein SeltenesWesen). Tauscht guenstiger als die anderen und gibt als Einziger ein Schuppentotem her, und
 * fuer ein Drachenherz ein Drachenei.
 */
public class Schuppenaeltester extends Schuppling
{
    public Schuppenaeltester(final EntityType<? extends Schuppenaeltester> type, final Level level)
    {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public boolean wild()
    {
        return false;
    }

    @Override
    public boolean gruender()
    {
        return false;
    }

    @Override
    protected boolean hatSchild()
    {
        return false;
    }

    @Override
    protected int anzahlAngebote()
    {
        return 17;
    }

    @Override
    protected List<MerchantOffer> auswahl()
    {
        return new ArrayList<>(List.of(
                tausch(Items.GOLD_INGOT, 2, FremdeItems.SEGELHAUT, 1),
                tausch(Items.COD, 5, FremdeItems.SEGELHAUT, 1),
                tausch(Items.GOLD_INGOT, 5, FremdeItems.SALAMANDERHAUT, 1),
                tausch(Items.SALMON, 4, FremdeItems.PANZERPLATTE, 1),
                tausch(Items.GOLD_INGOT, 6, FremdeItems.LINDWURMSCHUPPE, 1),
                tausch(Items.GOLD_INGOT, 12, FremdeItems.SCHUPPENTOTEM_ITEM, 1),
                tausch(FremdeItems.ERDSCHUPPE, 6, FremdeItems.DRACHENSCHUPPE, 4),
                tausch(FremdeItems.WASSERSCHUPPE, 6, FremdeItems.DRACHENSCHUPPE, 4),
                tausch(FremdeItems.LUFTSCHUPPE, 6, FremdeItems.DRACHENSCHUPPE, 4),
                tausch(FremdeItems.LICHTSCHUPPE, 6, FremdeItems.DRACHENSCHUPPE, 4),
                tausch(FremdeItems.SCHATTENSCHUPPE, 6, FremdeItems.DRACHENSCHUPPE, 4),
                herz(fantasyserver.fremde.drache.Drachenelement.FEUER, FremdeItems.DRACHENEI_ITEM),
                herz(fantasyserver.fremde.drache.Drachenelement.ERDE, FremdeItems.ERDDRACHENEI_ITEM),
                herz(fantasyserver.fremde.drache.Drachenelement.WASSER, FremdeItems.WASSERDRACHENEI_ITEM),
                herz(fantasyserver.fremde.drache.Drachenelement.LUFT, FremdeItems.LUFTDRACHENEI_ITEM),
                herz(fantasyserver.fremde.drache.Drachenelement.LICHT, FremdeItems.LICHTDRACHENEI_ITEM),
                herz(fantasyserver.fremde.drache.Drachenelement.DUNKELHEIT, FremdeItems.SCHATTENDRACHENEI_ITEM)));
    }

    /** Ein Ei gibt es nur gegen das Herz eines alten Drachen: Es soll schwer zu bekommen sein. */
    private static MerchantOffer herz(final fantasyserver.fremde.drache.Drachenelement element, final net.minecraft.world.level.ItemLike ei)
    {
        return new MerchantOffer(new net.minecraft.world.item.trading.ItemCost(FremdeItems.DRACHENHERZ.get()).withComponents(b -> b.expect(
                fantasyserver.fremde.drache.Drachenherz.HERKUNFT.get(),
                new fantasyserver.fremde.drache.Drachenherz.Herkunft(element, fantasyserver.fremde.drache.Drachenstufe.ALT))),
                java.util.Optional.empty(), new net.minecraft.world.item.ItemStack(ei), 1, 2, 0f);
    }
}
