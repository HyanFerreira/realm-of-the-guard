package net.hfstack.realmguard.screen;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.hfstack.realmguard.network.payload.ConfirmSettlementRegistrationC2SPayload;
import net.hfstack.realmguard.service.SettlementService;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public final class SettlementNamingScreen extends Screen {
    private static final int PANEL_WIDTH = 320;
    private static final int PANEL_HEIGHT = 126;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int MUTED = 0xFFBBBBBB;

    private final BlockPos anchor;
    private final String suggestedName;
    private TextFieldWidget nameField;
    private ButtonWidget confirmButton;

    public SettlementNamingScreen(BlockPos anchor, String suggestedName) {
        super(Text.translatable("screen.realmguard.naming.title"));
        this.anchor = anchor.toImmutable();
        this.suggestedName = suggestedName;
    }

    public static void open(BlockPos anchor, String suggestedName) {
        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> client.setScreen(new SettlementNamingScreen(anchor, suggestedName)));
    }

    @Override
    protected void init() {
        int x = (width - PANEL_WIDTH) / 2;
        int y = (height - PANEL_HEIGHT) / 2;

        nameField = new TextFieldWidget(
                textRenderer,
                x + 18,
                y + 48,
                PANEL_WIDTH - 36,
                20,
                Text.translatable("screen.realmguard.naming.field")
        );
        nameField.setMaxLength(SettlementService.MAXIMUM_NAME_LENGTH);
        nameField.setText(suggestedName);
        nameField.setChangedListener(value -> confirmButton.active = !value.strip().isEmpty());
        addDrawableChild(nameField);

        confirmButton = ButtonWidget.builder(
                Text.translatable("screen.realmguard.naming.confirm"),
                button -> confirm()
        ).dimensions(x + PANEL_WIDTH / 2 - 104, y + 86, 100, 20).build();
        confirmButton.active = !suggestedName.strip().isEmpty();
        addDrawableChild(confirmButton);

        addDrawableChild(ButtonWidget.builder(
                Text.translatable("screen.realmguard.naming.cancel"),
                button -> close()
        ).dimensions(x + PANEL_WIDTH / 2 + 4, y + 86, 100, 20).build());

        setInitialFocus(nameField);
        nameField.setSelectionStart(0);
        nameField.setSelectionEnd(nameField.getText().length());
    }

    private void confirm() {
        String name = nameField.getText().strip();
        if (name.isEmpty()) {
            return;
        }
        ClientPlayNetworking.send(new ConfirmSettlementRegistrationC2SPayload(anchor, name));
        close();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = (width - PANEL_WIDTH) / 2;
        int y = (height - PANEL_HEIGHT) / 2;

        context.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xF0101010);
        context.fill(x, y, x + PANEL_WIDTH, y + 1, WHITE);
        context.fill(x, y + PANEL_HEIGHT - 1, x + PANEL_WIDTH, y + PANEL_HEIGHT, WHITE);
        context.fill(x, y, x + 1, y + PANEL_HEIGHT, WHITE);
        context.fill(x + PANEL_WIDTH - 1, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, WHITE);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 12, WHITE);
        context.drawCenteredTextWithShadow(
                textRenderer,
                Text.translatable("screen.realmguard.naming.anchor", anchor.getX(), anchor.getY(), anchor.getZ()),
                width / 2,
                y + 28,
                MUTED
        );
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
