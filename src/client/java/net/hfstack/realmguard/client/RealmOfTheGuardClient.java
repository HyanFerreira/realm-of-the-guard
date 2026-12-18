package net.hfstack.realmguard.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.hfstack.realmguard.network.payload.OpenSettlementNamingS2CPayload;
import net.hfstack.realmguard.screen.SettlementNamingScreen;
import net.hfstack.realmguard.network.payload.BuildingPreviewS2CPayload;
import net.hfstack.realmguard.network.payload.ClearBuildingPreviewS2CPayload;

public class RealmOfTheGuardClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BuildingPreviewRenderer.initialize();
		ClientPlayNetworking.registerGlobalReceiver(
				OpenSettlementNamingS2CPayload.ID,
				(payload, context) -> SettlementNamingScreen.open(payload.anchor(), payload.suggestedName())
		);
		ClientPlayNetworking.registerGlobalReceiver(
				BuildingPreviewS2CPayload.ID,
				(payload, context) -> BuildingPreviewRenderer.show(payload.min(), payload.max(), payload.durationTicks())
		);
		ClientPlayNetworking.registerGlobalReceiver(
				ClearBuildingPreviewS2CPayload.ID,
				(payload, context) -> BuildingPreviewRenderer.clear()
		);
	}
}
