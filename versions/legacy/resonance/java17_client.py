"""旧版网络消息使用独立的坐标和拍数，仍只发给正在跟踪祭坛的客户端"""
from changes import add_import, section


def adapt(name, text):
    """老版顶点缓冲和网络包都要显式结束写入"""
    if name == "AmethystPassage":
        text = text.replace("        AltarLight.register();\n", "")
    if name == "AltarView":
        text = receiver(text)
    if name in ("AltarBeams", "BlastBurst", "BlastShape"):
        text = text.replace("buffer.addVertex(pose, (float) point.x, (float) point.y, (float) point.z).setColor(color);",
                            """buffer.vertex(pose.pose(), (float) point.x, (float) point.y, (float) point.z);
        buffer.color(color);
        buffer.endVertex();""")
    if name == "Channel":
        text = text.replace("vertices.addVertex(pose,", "vertices.vertex(pose.pose(),")
        text = text.replace("vertices.setColor(", "vertices.color(")
        text = text.replace("vertices.setUv(", "vertices.uv(")
        text = text.replace("0.25F + u / 2", "4 + u * 8")
        text = text.replace("0.25F + v / 2", "4 + v * 8")
        text = text.replace("vertices.setLight(", "vertices.uv2(")
        text = text.replace("vertices.setOverlay(", "vertices.overlayCoords(")
        text = text.replace("vertices.setNormal(pose,", "vertices.normal(pose.normal(),")
        text = text.replace("face.getStepZ());", "face.getStepZ());\n        vertices.endVertex();")
    if name == "ListenerView":
        text = text.replace("boss.getScale()", "boss.modelScale()")
    if name == "ArenaGuardian":
        text = text.rstrip()[:-1] + """
    /** 各种守卫与碰撞箱共用同一个模型缩放比例 */
    public abstract float modelScale();
}
"""
    if name == "CreatureRenderer":
        text = add_import(text, "dev.sapphirelogic.resonance.tools.creature.ArenaGuardian")
        text = text.replace("state.scale = mob.getScale();", """if (mob instanceof ArenaGuardian guardian) {
            state.scale = guardian.modelScale();
        }""")
    return text


def receiver(text):
    """先在网络线程复制坐标和拍数，再交给客户端主线程更新光束"""
    text = add_import(text, "net.minecraft.network.FriendlyByteBuf")
    text = add_import(text, "net.fabricmc.fabric.api.networking.v1.PacketSender")
    text = text.replace("ClientPlayNetworking.PlayPayloadHandler<AltarLight>", "ClientPlayNetworking.PlayChannelHandler")
    text = section(text, "    public void receive(AltarLight", "        if (level != current)",
                   """    public void receive(Minecraft client, ClientPacketListener connection, FriendlyByteBuf input, PacketSender sender) {
        AltarLight light = new AltarLight(input.readBlockPos(), input.readByte());
        client.execute(new Update(client, light));
    }

    /** 切换世界时还未处理的网络消息不能写入新世界 */
    private final class Update implements Runnable {
        private final Level world;
        private final AltarLight packet;

        /** 记住接收消息时的世界和光束状态 */
        Update(Minecraft client, AltarLight packet) {
            this.world = client.level;
            this.packet = packet;
        }

        /** 使用原来的维度对象核对这次消息 */
        @Override
        public void run() {
            if (world != null && Minecraft.getInstance().level == world) {
                apply(world, packet);
            }
        }
    }

    /** 将新的拍数写到对应位置，不影响其他祭坛 */
    private void apply(Level current, AltarLight packet) {
""")
    return text
