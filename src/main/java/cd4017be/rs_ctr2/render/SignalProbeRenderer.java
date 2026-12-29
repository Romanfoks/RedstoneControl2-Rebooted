package cd4017be.rs_ctr2.render;

import static cd4017be.api.grid.IGridHost.posOfport;
import static cd4017be.lib.text.TooltipUtil.format;
import static cd4017be.lib.text.TooltipUtil.translate;
import static java.lang.Math.max;

import com.mojang.blaze3d.vertex.PoseStack;


import cd4017be.api.grid.GridPart;
import cd4017be.api.grid.IGridHost;
import cd4017be.lib.render.model.JitBakedModel;
import cd4017be.lib.util.VoxelShape4x4x4;
import cd4017be.rs_ctr2.integration.SableProbeCompat;
import cd4017be.rs_ctr2.integration.SableProbeCompat.Target;
import cd4017be.rs_ctr2.item.SignalProbeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Quaternionf;

/** @author CD4017BE */
@OnlyIn(Dist.CLIENT)
public class SignalProbeRenderer extends BlockEntityWithoutLevelRenderer {

	private static final Quaternionf[] ROTATIONS = new Quaternionf[6];
	static {
		Quaternionf q = new Quaternionf().rotateX((float)Math.toRadians(90));
		for (Direction d : Direction.values()) {
			Quaternionf rot = d.getRotation();
			rot.mul(q);
			ROTATIONS[d.ordinal() & 1 | d.getAxis().ordinal() << 1] = rot;
		}
	}
	private final VoxelShape4x4x4 bounds;
	private final JitBakedModel model;

	public SignalProbeRenderer(BlockEntityRenderDispatcher dispatcher, net.minecraft.client.model.geom.EntityModelSet modelSet) {
		super(dispatcher, modelSet);
		this.bounds = new VoxelShape4x4x4();
		this.model = new JitBakedModel(0);
	}

	public static ResourceLocation baseModel(Item item) {
		ResourceLocation model = item.builtInRegistryHolder().key().location();
		return ResourceLocation.fromNamespaceAndPath(model.getNamespace(), "item/" + model.getPath() + "_base");
	}

	@Override
	public void renderByItem(
		ItemStack stack, ItemDisplayContext transform, PoseStack mat,
		MultiBufferSource vb, int light, int overlay
	) {
		Minecraft mc = Minecraft.getInstance();
		mat.translate(0.5, 0.5, 0.5);
		//registered via ModelEvent.RegisterAdditional as standalone model
		ModelResourceLocation modelLoc = ModelResourceLocation.standalone(baseModel(stack.getItem()));
		BakedModel model = mc.getModelManager().getModel(modelLoc);
		mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, mat, vb, light, overlay, model);
		if (transform != ItemDisplayContext.FIRST_PERSON_LEFT_HAND
			&& transform != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
			&& transform != ItemDisplayContext.THIRD_PERSON_LEFT_HAND
			&& transform != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
		) return;
		mat.pushPose();
		mat.translate(-0.1875, 0.4375, 0.032);
		mat.scale(1F/256F, -1F/256F, 1F/256F);
		Printer p = new Printer(vb, mat, 0xf0).color(0xffffff00);
		mat.popPose();
		CompoundTag nbt = cd4017be.lib.util.ItemFluidUtil.createTag(stack);
		drawDisplay(nbt, p, mat, vb, 0xf0, overlay);
	}

	private void drawDisplay(
		CompoundTag nbt, Printer pr, PoseStack mat,
		MultiBufferSource rtb, int light, int overlay
	) {
		int[] ports = SignalProbeItem.readPorts(nbt);
		if (ports == null) {
			pr.row(5).col(2).print(translate("state.rs_ctr2.no_connection"));
			return;
		}
		mat.pushPose();
		mat.scale(1, 1, 0.5F);
		mat.translate(-0.0625, 0.3125, 0.125);
		Minecraft mc = Minecraft.getInstance();
		mat.mulPose(com.mojang.math.Axis.XP.rotationDegrees(mc.player.getXRot()));
		mat.mulPose(com.mojang.math.Axis.YP.rotationDegrees(mc.player.getYRot() + 180));
		pr.row(5).col(64).print(drawBlock(
			mat, mc, nbt, BlockPos.of(nbt.getLong("bp")),
			nbt.getByte("gp"), rtb, light, overlay
		).getHoverName(), 96);
		long b = bounds.grid;
		mat.scale(1F/32F, 1F/32F, 1F/32F);
		Font fr = mc.font;
		int n = 0;
		for (int i = 0; i < ports.length; i++) {
			int port = ports[i];
			if (port == 0) continue;
			n++;
			mat.pushPose();
			mat.translate(port << 2 & 60, port >> 2 & 60, port >> 6 & 60);
			int ax = (Integer.numberOfTrailingZeros(~port & 0x111) >> 1);
			int p = posOfport(port - 0x111);
			if (p >= 0 && ((b >> p & 1) != 0 || posOfport(port) < 0)) ax |= 1;
			mat.mulPose(ROTATIONS[ax % 6]);
			mat.translate(0, 0, -.5);
			String s = Integer.toString(i);
			fr.drawInBatch(s, (fr.width(s)-1) * -.5F, -3.5F, port << 1 < 0 ? 0xffffff80 : -1, false, mat.last().pose(), rtb, Font.DisplayMode.NORMAL, 0, light);
			mat.popPose();
		}
		mat.popPose();
		pr.row(48).col(64).color(-1).print(format("state.rs_ctr2.ports", n));
		pr.row(64);
		for (String s : SignalProbeItem.readInfo(nbt).split("\n"))
			pr.col(2).print(s).nl();
		//link debug readout only visible with F3 debug screen enabled
		if (!mc.getDebugOverlay().showDebugScreen() || !nbt.contains("ports", Tag.TAG_LONG_ARRAY)) return;
		long[] arr = nbt.getLongArray("ports");
		pr.nl().col(2).print(translate("state.rs_ctr2.links"));
		long used = 0;
		for (int i = 0; i < arr.length; i++) {
			long x = arr[i];
			if (x == 0) continue;
			String s;
			boolean nl = true;
			switch((int)(x >> 60) & 3) {
			case 0:
				s = format("state.rs_ctr2.link0", i, x >> 48 & 0xff);
				used |= 1L << i;
				break;
			case 1:
				s = format("state.rs_ctr2.link1", i, (int)x, x >> 48 & 0xff);
				used |= 1L << i;
				break;
			case 2:
				int j = (int)x >> 16 & 0xff;
				if (j > i || (used >> j & 1) != 0) continue;
				s = format("state.rs_ctr2.link2", i, j);
				break;
			default:
				s = format("state.rs_ctr2.link3", i, (int)x);
				if (pr.x < 75) {
					pr.col(80);
					nl = false;
				}
			}
			if (nl) pr.nl().col(2);
			pr.color(x << 1 < 0 ? 0xffffff80 : 0xffc0c0c0).print(s);
		}
	}

	private ItemStack drawBlock(
		PoseStack mat, Minecraft mc, CompoundTag nbt, BlockPos pos, byte gp,
		MultiBufferSource rtb, int light, int overlay
	) {
		Target target = nbt.hasUUID("sp")
			? SableProbeCompat.query(mc.level, nbt.getUUID("sp"), pos, gp >= 0) : null;
		if (nbt.hasUUID("sp") && target == null) return ItemStack.EMPTY;
		pos = target != null ? target.pos : pos;
		if (gp < 0) {
			mat.scale(.125F, .125F, .125F);
			mat.translate(-.5, -.5, -.5);
			BlockState state = target != null ? target.state : mc.level.getBlockState(pos);
			if (state == null || state.isAir()) return ItemStack.EMPTY;
			mat.pushPose();
			ModelData data = mc.level.getModelData(pos);
			if (data == null) data = ModelData.EMPTY;
			BlockRenderDispatcher renderer = mc.getBlockRenderer();
			net.minecraft.client.renderer.RenderType renderType = net.minecraft.client.renderer.ItemBlockRenderTypes.getRenderType(state, false);
			renderer.renderSingleBlock(state, mat, rtb, light, overlay, data, renderType);
			mat.popPose();
			bounds.grid = System.currentTimeMillis() << 54 >> 63;
			return new ItemStack(state.getBlock().asItem());
		}
		BlockEntity te = target != null ? target.entity : mc.level.getBlockEntity(pos);
		if (!(te instanceof IGridHost)) return ItemStack.EMPTY;
		long m = 1L << gp;
		GridPart part = ((IGridHost)te).findPart(p -> (p.bounds & m) != 0 && p.ports.length != 0);
		if (part == null) return ItemStack.EMPTY;
		bounds.grid = part.bounds;
		int x0 = bounds.firstFull(net.minecraft.core.Direction.Axis.X), y0 = bounds.firstFull(net.minecraft.core.Direction.Axis.Y), z0 = bounds.firstFull(net.minecraft.core.Direction.Axis.Z);
		int x1 = bounds.lastFull(net.minecraft.core.Direction.Axis.X), y1 = bounds.lastFull(net.minecraft.core.Direction.Axis.Y), z1 = bounds.lastFull(net.minecraft.core.Direction.Axis.Z);
		float scale = .5F / max(max(x1-x0, y1-y0), z1-z0);
		mat.scale(scale, scale, scale);
		mat.translate((x0+x1) * -.125, (y0+y1) * -.125, (z0+z1) * -.125);
		part.fillModel(model.clear(), part.getLayer() >= 0 ? part.bounds : 0L);
		model.render(rtb, mat.last(), light, overlay);
		return part.asItemStack();
	}

}