package me.stringclient.mixin;

import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Prepends the String Client badge glyph to every player nametag, right
 * before the username. The "1.5x gap" between the badge and the name isn't
 * a separate space character — it's baked directly into the bitmap glyph
 * itself (assets/stringclient/textures/font/nametag_badge.png is the 8x8
 * icon plus 12px of transparent padding, i.e. the icon width plus 1.5x that
 * width again — see assets/stringclient/font/badge.json), so the spacing is
 * exact and can't drift from font-rendering quirks around literal space
 * characters.
 *
 * Targets {@link PlayerEntityRenderer#renderLabelIfPresent}, which overrides
 * the generic {@code EntityRenderer} version specifically for players — so
 * this only ever touches player nametags, never mob/entity labels.
 */
@Mixin(PlayerEntityRenderer.class)
public class PlayerLabelMixin {
	private static final Identifier BADGE_FONT = Identifier.of("stringclient", "badge");
	// U+E000 — the private-use codepoint mapped to the badge glyph in
	// assets/stringclient/font/badge.json.
	private static final Text BADGE = Text.literal("").setStyle(Style.EMPTY.withFont(new StyleSpriteSource.Font(BADGE_FONT)));

	@ModifyArg(
		method = "renderLabelIfPresent",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;submitLabel(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/util/math/Vec3d;ILnet/minecraft/text/Text;ZIDLnet/minecraft/client/render/state/CameraRenderState;)V"),
		index = 3
	)
	private Text stringclient$prependBadge(Text playerName) {
		return Text.empty().append(BADGE).append(playerName);
	}
}
