package cd4017be.rs_ctr2.render;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import net.minecraft.network.chat.Component;

/**@author CD4017BE */
public class Printer {
	public final Font fr;
	private final MultiBufferSource rtb;
	private final Matrix4f mat;
	private final int light;
	public int x, y, color = -1;

	@SuppressWarnings("resource")
	public Printer(MultiBufferSource rtb, PoseStack mat, int light) {
		this.fr = Minecraft.getInstance().font;
		this.rtb = rtb;
		this.mat = new org.joml.Matrix4f(mat.last().pose());
		this.light = light;
	}

	public Printer col(int x) {
		this.x = x;
		return this;
	}

	public Printer row(int y) {
		this.y = y;
		return this;
	}

	public Printer color(int c) {
		color = c;
		return this;
	}

	public Printer nl() {
		y += fr.lineHeight;
		x = 0;
		return this;
	}

	public Printer print(String s) {
		x += fr.drawInBatch(s, x, y, color, false, mat, rtb, Font.DisplayMode.NORMAL, 0, light);
		return this;
	}

	public void print(Component t, int w) {
		for (FormattedCharSequence rop : fr.split(t, w)) {
			fr.drawInBatch(rop, x, y, color, false, mat, rtb, Font.DisplayMode.NORMAL, 0, light);
			y += fr.lineHeight;
		}
	}
}