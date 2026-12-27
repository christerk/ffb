package com.fumbbl.ffb.dialog;

import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;
import com.fumbbl.ffb.CommonProperty;
import com.fumbbl.ffb.FieldCoordinate;
import com.fumbbl.ffb.IDialogParameter;
import com.fumbbl.ffb.SkillUse;
import com.fumbbl.ffb.factory.IFactorySource;
import com.fumbbl.ffb.json.IJsonOption;
import com.fumbbl.ffb.json.UtilJson;
import com.fumbbl.ffb.model.skill.Skill;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * @author Kalimar
 */
public class DialogSkillUseParameter implements PlayerDialogParameter {

	private String fPlayerId, defaultValueKey;
	private Skill fSkill, modifyingSkill;
	private int fMinimumRoll;
	private boolean showNeverUse;
	private SkillUse skillUse;
	private final List<String> messages = new ArrayList<>();

	private CommonProperty menuProperty;
	private FieldCoordinate thrownPlayerCoordinate;

	public DialogSkillUseParameter() {
		super();
	}

	public DialogSkillUseParameter(String pPlayerId, Skill pSkill, int pMinimumRoll) {
		this(pPlayerId, pSkill, pMinimumRoll, null, null, null, false, null);
	}

	public DialogSkillUseParameter(String pPlayerId, Skill pSkill, int pMinimumRoll, List<String> messages) {
		this(pPlayerId, pSkill, pMinimumRoll, null, null, null, false, null, messages);
	}

	public DialogSkillUseParameter(String pPlayerId, Skill pSkill, int pMinimumRoll, SkillUse skillUse) {
		this(pPlayerId, pSkill, pMinimumRoll, null, null, null, false, skillUse);
	}

	public DialogSkillUseParameter(String pPlayerId, Skill pSkill, int pMinimumRoll, CommonProperty menuProperty,
		String defaultValueKey) {
		this(pPlayerId, pSkill, pMinimumRoll, null, menuProperty, defaultValueKey, false, null);
	}

	public DialogSkillUseParameter(String pPlayerId, Skill pSkill, int pMinimumRoll, Skill modifyingSkill) {
		this(pPlayerId, pSkill, pMinimumRoll, modifyingSkill, null, null, false, null);
	}

	public DialogSkillUseParameter(String pPlayerId, Skill pSkill, int pMinimumRoll, boolean showNeverUse) {
		this(pPlayerId, pSkill, pMinimumRoll, null, null, null, showNeverUse, null);
	}

	public DialogSkillUseParameter(String pPlayerId, Skill pSkill, int pMinimumRoll, Skill modifyingSkill,
		CommonProperty menuProperty, String defaultValueKey, boolean showNeverUse, SkillUse skillUse) {
		this(pPlayerId, pSkill, pMinimumRoll, modifyingSkill, menuProperty, defaultValueKey, showNeverUse, skillUse, null);
	}

	public DialogSkillUseParameter(String pPlayerId, Skill pSkill, int pMinimumRoll, Skill modifyingSkill,
		CommonProperty menuProperty, String defaultValueKey, boolean showNeverUse, SkillUse skillUse,
		List<String> messages) {
		this(pPlayerId, pSkill, pMinimumRoll, modifyingSkill, menuProperty, defaultValueKey, showNeverUse, skillUse,
			messages, null);
	}

	public DialogSkillUseParameter(String pPlayerId, Skill pSkill, int pMinimumRoll, Skill modifyingSkill,
		CommonProperty menuProperty, String defaultValueKey, boolean showNeverUse, SkillUse skillUse,
		List<String> messages, FieldCoordinate thrownPlayerCoordinate) {
		fPlayerId = pPlayerId;
		fSkill = pSkill;
		fMinimumRoll = pMinimumRoll;
		this.modifyingSkill = modifyingSkill;
		this.menuProperty = menuProperty;
		this.defaultValueKey = defaultValueKey;
		this.showNeverUse = showNeverUse;
		this.skillUse = skillUse;
		if (messages != null) {
			this.messages.addAll(messages);
		}
		this.thrownPlayerCoordinate = thrownPlayerCoordinate;
	}

	public DialogId getId() {
		return DialogId.SKILL_USE;
	}

	public String getPlayerId() {
		return fPlayerId;
	}

	public Skill getSkill() {
		return fSkill;
	}

	public int getMinimumRoll() {
		return fMinimumRoll;
	}

	public Skill getModifyingSkill() {
		return modifyingSkill;
	}

	public CommonProperty getMenuProperty() {
		return menuProperty;
	}

	public String getDefaultValueKey() {
		return defaultValueKey;
	}

	public boolean isShowNeverUse() {
		return showNeverUse;
	}

	public SkillUse getSkillUse() {
		return skillUse;
	}

	/**
	 * @return additional lines shown below the question, e.g. why the coach is asked at all
	 */
	public List<String> getMessages() {
		return Collections.unmodifiableList(messages);
	}

	/**
	 * @return square in which the thrown player is shown as long as the dialog is open, null to not show the player
	 */
	public FieldCoordinate getThrownPlayerCoordinate() {
		return thrownPlayerCoordinate;
	}

	// transformation

	public IDialogParameter transform() {
		return new DialogSkillUseParameter(getPlayerId(), getSkill(), getMinimumRoll(), modifyingSkill, menuProperty,
			defaultValueKey, showNeverUse, skillUse, messages, FieldCoordinate.transform(thrownPlayerCoordinate));
	}

	// JSON serialization

	public JsonObject toJsonValue() {
		JsonObject jsonObject = new JsonObject();
		IJsonOption.DIALOG_ID.addTo(jsonObject, getId());
		IJsonOption.PLAYER_ID.addTo(jsonObject, fPlayerId);
		IJsonOption.SKILL.addTo(jsonObject, fSkill);
		IJsonOption.MINIMUM_ROLL.addTo(jsonObject, fMinimumRoll);
		IJsonOption.MODIFYING_SKILL.addTo(jsonObject, modifyingSkill);
		if (menuProperty != null) {
			IJsonOption.MENU_PROPERTY.addTo(jsonObject, menuProperty.getKey());
		}
		IJsonOption.DEFAULT_VALUE_KEY.addTo(jsonObject, defaultValueKey);
		IJsonOption.SHOW_NEVER_USE.addTo(jsonObject, showNeverUse);
		IJsonOption.SKILL_USE.addTo(jsonObject, skillUse);
		IJsonOption.MESSAGE_ARRAY.addTo(jsonObject, messages);
		if (thrownPlayerCoordinate != null) {
			IJsonOption.PLAYER_COORDINATE.addTo(jsonObject, thrownPlayerCoordinate);
		}
		return jsonObject;
	}

	public DialogSkillUseParameter initFrom(IFactorySource source, JsonValue jsonValue) {
		JsonObject jsonObject = UtilJson.toJsonObject(jsonValue);
		UtilDialogParameter.validateDialogId(this, (DialogId) IJsonOption.DIALOG_ID.getFrom(source, jsonObject));
		fPlayerId = IJsonOption.PLAYER_ID.getFrom(source, jsonObject);
		fSkill = (Skill) IJsonOption.SKILL.getFrom(source, jsonObject);
		fMinimumRoll = IJsonOption.MINIMUM_ROLL.getFrom(source, jsonObject);
		modifyingSkill = (Skill) IJsonOption.MODIFYING_SKILL.getFrom(source, jsonObject);
		if (IJsonOption.MENU_PROPERTY.isDefinedIn(jsonObject)) {
			menuProperty = CommonProperty.forKey(IJsonOption.MENU_PROPERTY.getFrom(source, jsonObject));
		}
		defaultValueKey = IJsonOption.DEFAULT_VALUE_KEY.getFrom(source, jsonObject);
		if (IJsonOption.SHOW_NEVER_USE.isDefinedIn(jsonObject)) {
			showNeverUse = IJsonOption.SHOW_NEVER_USE.getFrom(source, jsonObject);
		}
		skillUse = (SkillUse) IJsonOption.SKILL_USE.getFrom(source, jsonObject);
		messages.clear();
		if (IJsonOption.MESSAGE_ARRAY.isDefinedIn(jsonObject)) {
			messages.addAll(Arrays.asList(IJsonOption.MESSAGE_ARRAY.getFrom(source, jsonObject)));
		}
		thrownPlayerCoordinate = IJsonOption.PLAYER_COORDINATE.getFrom(source, jsonObject);
		return this;
	}

}
