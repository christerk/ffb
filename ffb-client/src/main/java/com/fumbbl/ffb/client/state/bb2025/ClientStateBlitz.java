package com.fumbbl.ffb.client.state.bb2025;

import com.fumbbl.ffb.RulesCollection;
import com.fumbbl.ffb.client.ActionKey;
import com.fumbbl.ffb.client.FantasyFootballClientAwt;
import com.fumbbl.ffb.client.state.AbstractClientStateBlitz;
import com.fumbbl.ffb.client.state.MenuItemConfig;
import com.fumbbl.ffb.client.state.logic.BlitzLogicModule;
import com.fumbbl.ffb.client.state.logic.ClientAction;
import com.fumbbl.ffb.client.state.logic.Influences;
import com.fumbbl.ffb.client.state.logic.interaction.ActionContext;
import com.fumbbl.ffb.client.state.logic.interaction.InteractionResult;
import com.fumbbl.ffb.model.Player;

import java.util.LinkedHashMap;
import java.util.Map;

@RulesCollection(RulesCollection.Rules.BB2025)
public class ClientStateBlitz extends AbstractClientStateBlitz<BlitzLogicModule> {

	private final ClientStateBlockExtension blockExtension = new ClientStateBlockExtension();

	public ClientStateBlitz(FantasyFootballClientAwt client) {
		super(client, new BlitzLogicModule(client));
	}

	@Override
	protected void evaluateClick(InteractionResult result, Player<?> player) {
		switch (result.getKind()) {
			case SELECT_ACTION:
				createAndShowPopupMenuForPlayer(player, result.getActionContext());
				break;
			default:
				super.evaluateClick(result, player);
				break;
		}
	}

	@Override
	protected boolean blockExtensionKeyPressed(ActionKey actionKey) {
		return blockExtension.actionKeyPressed(this, actionKey, logicModule::blitzTargetFor);
	}

	@Override
	protected Map<Influences, Map<ClientAction, MenuItemConfig>> influencedItemConfigs() {
		Map<Influences, Map<ClientAction, MenuItemConfig>> influences = super.influencedItemConfigs();
		influences.putAll(blockExtension.influencedItemConfigs());
		return influences;
	}

	@Override
	protected LinkedHashMap<ClientAction, MenuItemConfig> itemConfigs(ActionContext actionContext) {
		LinkedHashMap<ClientAction, MenuItemConfig> itemConfigs = super.itemConfigs(actionContext);
		itemConfigs.putAll(blockExtension.itemConfigs());
		return itemConfigs;
	}

	@Override
	protected Map<Integer, ClientAction> actionMapping(int menuIndex) {
		Map<Integer, ClientAction> actionMapping = super.actionMapping(menuIndex);
		actionMapping.putAll(blockExtension.actionMapping());
		return actionMapping;
	}
}
