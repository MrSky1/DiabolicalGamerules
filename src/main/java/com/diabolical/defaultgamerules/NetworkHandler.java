package com.diabolical.defaultgamerules;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class NetworkHandler {
    private NetworkHandler() {}

    public record OpenPrompt(boolean realPrompt, boolean testPrompt) implements CustomPacketPayload {
        public static final Type<OpenPrompt> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DiabolicalDefaultGamerules.MOD_ID, "open_old_world_prompt"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenPrompt> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, OpenPrompt::realPrompt, ByteBufCodecs.BOOL, OpenPrompt::testPrompt, OpenPrompt::new);
        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record PromptResponse(boolean yes, boolean dontAskAgain, boolean realPrompt, boolean testPrompt) implements CustomPacketPayload {
        public static final Type<PromptResponse> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DiabolicalDefaultGamerules.MOD_ID, "old_world_prompt_response"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PromptResponse> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.BOOL, PromptResponse::yes,
                        ByteBufCodecs.BOOL, PromptResponse::dontAskAgain,
                        ByteBufCodecs.BOOL, PromptResponse::realPrompt,
                        ByteBufCodecs.BOOL, PromptResponse::testPrompt,
                        PromptResponse::new
                );
        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record RequestEditor() implements CustomPacketPayload {
        public static final Type<RequestEditor> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DiabolicalDefaultGamerules.MOD_ID, "request_editor"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RequestEditor> STREAM_CODEC =
                StreamCodec.of((buf, payload) -> {}, buf -> new RequestEditor());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record OpenEditor(String snapshot) implements CustomPacketPayload {
        public static final Type<OpenEditor> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DiabolicalDefaultGamerules.MOD_ID, "open_editor"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenEditor> STREAM_CODEC =
                StreamCodec.of((buf, payload) -> buf.writeUtf(payload.snapshot(), 32767),
                        buf -> new OpenEditor(buf.readUtf(32767)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SaveEditor(String snapshot) implements CustomPacketPayload {
        public static final Type<SaveEditor> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DiabolicalDefaultGamerules.MOD_ID, "save_editor"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SaveEditor> STREAM_CODEC =
                StreamCodec.of((buf, payload) -> buf.writeUtf(payload.snapshot(), 32767),
                        buf -> new SaveEditor(buf.readUtf(32767)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    // 0 = success, 1 = save error, 2 = permission denied, 3 = no changes.
    public record EditorSaveResult(int resultCode, boolean rainbowOutline, boolean animatedText, boolean buttonsVisible) implements CustomPacketPayload {
        public static final Type<EditorSaveResult> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(DiabolicalDefaultGamerules.MOD_ID, "editor_save_result"));
        public static final StreamCodec<RegistryFriendlyByteBuf, EditorSaveResult> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, EditorSaveResult::resultCode,
                        ByteBufCodecs.BOOL, EditorSaveResult::rainbowOutline,
                        ByteBufCodecs.BOOL, EditorSaveResult::animatedText,
                        ByteBufCodecs.BOOL, EditorSaveResult::buttonsVisible,
                        EditorSaveResult::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void openEditor(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenEditor(GameruleDefaults.editorSnapshot()));
    }

    public static void requestServerEditor() {
        PacketDistributor.sendToServer(new RequestEditor());
    }

    public static void saveEditor(String snapshot) {
        PacketDistributor.sendToServer(new SaveEditor(snapshot));
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(RequestEditor.TYPE, RequestEditor.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        if (player.hasPermissions(2)) openEditor(player);
                        else {
                            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("No permissions, gamerules can't be edited.").withStyle(net.minecraft.ChatFormatting.RED));
                            PacketDistributor.sendToPlayer(player, new EditorSaveResult(2, GameruleDefaults.rainbowOnHover(), GameruleDefaults.editorButtonTextAnimated(), GameruleDefaults.gameruleEditorButtonsVisible()));
                        }
                    }
                }));
        registrar.playToClient(OpenPrompt.TYPE, OpenPrompt.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
                        ClientPromptHandler.open(payload.realPrompt(), payload.testPrompt());
                    }
                }));
        registrar.playToClient(EditorSaveResult.TYPE, EditorSaveResult.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
                        ClientEditorHandler.updateSaveResult(payload.resultCode(), payload.rainbowOutline(), payload.animatedText(), payload.buttonsVisible());
                    }
                }));
        registrar.playToClient(OpenEditor.TYPE, OpenEditor.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
                        ClientEditorHandler.openServerEditor(payload.snapshot());
                    }
                }));
        registrar.playToServer(SaveEditor.TYPE, SaveEditor.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        if (player.hasPermissions(2)) {
                            if (payload.snapshot().equals(GameruleDefaults.editorSnapshot())) {
                                PacketDistributor.sendToPlayer(player, new EditorSaveResult(3, GameruleDefaults.rainbowOnHover(), GameruleDefaults.editorButtonTextAnimated(), GameruleDefaults.gameruleEditorButtonsVisible()));
                                return;
                            }
                            try {
                                GameruleDefaults.applyEditorSnapshot(payload.snapshot(), player.getServer());
                                PacketDistributor.sendToPlayer(player, new EditorSaveResult(0, GameruleDefaults.rainbowOnHover(), GameruleDefaults.editorButtonTextAnimated(), GameruleDefaults.gameruleEditorButtonsVisible()));
                            } catch (java.io.IOException exception) {
                                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Failed to save editor configuration."));
                                PacketDistributor.sendToPlayer(player, new EditorSaveResult(1, GameruleDefaults.rainbowOnHover(), GameruleDefaults.editorButtonTextAnimated(), GameruleDefaults.gameruleEditorButtonsVisible()));
                            }
                        } else {
                            PacketDistributor.sendToPlayer(player, new EditorSaveResult(2, GameruleDefaults.rainbowOnHover(), GameruleDefaults.editorButtonTextAnimated(), GameruleDefaults.gameruleEditorButtonsVisible()));
                        }
                    }
                }));
        registrar.playToServer(PromptResponse.TYPE, PromptResponse.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) ServerLevelAccess.handle(player, payload);
                }));
    }

    public static void openPrompt(ServerPlayer player, boolean realPrompt, boolean testPrompt) {
        PacketDistributor.sendToPlayer(player, new OpenPrompt(realPrompt, testPrompt));
    }

    public static void respond(boolean yes, boolean dontAskAgain, boolean realPrompt, boolean testPrompt) {
        PacketDistributor.sendToServer(new PromptResponse(yes, dontAskAgain, realPrompt, testPrompt));
    }
}