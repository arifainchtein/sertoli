package com.teleonome.sertoli;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

import org.json.JSONArray;
import org.json.JSONObject;

import com.teleonome.framework.TeleonomeConstants;
import com.teleonome.framework.denome.Identity;
import com.teleonome.framework.utils.Utils;

/**
 * Where a panel sits on a page (Avocado hud/PanelPosition.hud, 2026-11-20): sets the Panel In Page Position of one
 * panel dene, Human Interface:&lt;Page&gt;:&lt;Panel&gt;, of a Teleonome that already has it. The lowest position
 * is drawn first. First made to put the Home Page Pills above the telepathons on Annabelle (recipe PillsFirst).
 * <p>
 * The sperm holds a post-homebox "Update DeneWord" action whose "DeneWords Update List" points at a dene of this
 * homeobox; each of its words has a Target (the DeneWord to change) and a Value (FertilizerEngine). The list is not
 * in the homeobox index, so it is not put into the Denome. Fertilizing fails when the panel is not there.
 */
public class PanelPositionHomeoBoxGenerator extends HomeboxGenerator {

	static final String EGG = "Egg";
	static final String POSITION_WORD = "Panel In Page Position";

	public JSONObject process(String teleonomeName, JSONObject part, int currentActionIndex, ArrayList externalDataDenesCreated) {
		String page = part.getString("Page").trim();
		String panel = part.getString("Panel").trim();
		int position = part.getInt(POSITION_WORD);
		String homeBoxName = part.optString("Homeobox Name", "Panel Position") + " " + panel;

		JSONObject result = new JSONObject();
		JSONObject homeBox = new JSONObject();
		result.put("Homeobox", homeBox);
		JSONArray actions = new JSONArray();
		result.put("Actions", actions);
		homeBox.put("Name", homeBoxName);
		JSONArray denes = new JSONArray();
		homeBox.put("Denes", denes);

		JSONObject metaData = dene(denes, "Meta Data", TeleonomeConstants.SPERM_DENE_TYPE_HOMEOBOX_METADATA, "");
		word(metaData, "Created On", new SimpleDateFormat(TeleonomeConstants.SPERM_DATE_FORMAT).format(new Date()), TeleonomeConstants.DATATYPE_STRING);
		word(metaData, "Description", panel + " of " + page + " to position " + position, TeleonomeConstants.DATATYPE_STRING);

		// the list of DeneWords to change: Target + Value each
		String listName = panel + " Position Update";
		JSONObject list = dene(denes, listName, null, "");
		JSONObject update = Utils.createDeneWordJSONObject(POSITION_WORD, position, null, TeleonomeConstants.DATATYPE_INTEGER, true);
		update.put(TeleonomeConstants.SPERM_ACTION_DENE_TARGET,
				new Identity(EGG, TeleonomeConstants.NUCLEI_HUMAN_INTERFACE, page, panel, POSITION_WORD).toString());
		list.getJSONArray("DeneWords").put(update);

		// the action that applies it, after the homeoboxes
		JSONObject action = new JSONObject();
		actions.put(action);
		action.put(TeleonomeConstants.DENEWORD_NAME_ATTRIBUTE, "Update " + panel + " Position");
		action.put(TeleonomeConstants.DENE_DENE_TYPE_ATTRIBUTE, TeleonomeConstants.SPERM_DENE_TYPE_UPDATE_DENEWORD_VALUE);
		JSONArray actionWords = new JSONArray();
		action.put("DeneWords", actionWords);
		actionWords.put(Utils.createDeneWordJSONObject(TeleonomeConstants.DENEWORD_ACTIVE, true, null, TeleonomeConstants.DATATYPE_BOOLEAN, true));
		actionWords.put(Utils.createDeneWordJSONObject(TeleonomeConstants.SPERM_ACTION_DENEWORD_EXECUTION_POSITION, currentActionIndex + 1, null, TeleonomeConstants.DATATYPE_INTEGER, true));
		actionWords.put(Utils.createDeneWordJSONObject(TeleonomeConstants.SPERM_ACTION_DENEWORD_EXECUTION_POINT, TeleonomeConstants.SPERM_ACTION_DENEWORD_EXECUTION_POINT_POST_HOMEBOX, null, TeleonomeConstants.DATATYPE_STRING, true));
		actionWords.put(Utils.createDeneWordJSONObject(TeleonomeConstants.SPERM_ACTION_DENWORD_UPDATE_VALUE_LIST,
				"@Sperm:Hypothalamus:" + homeBoxName + ":" + listName, null, TeleonomeConstants.DATATYPE_DENE_POINTER, true));

		// the homeobox index: nothing to put into the Denome
		JSONObject index = dene(denes, TeleonomeConstants.SPERM_HOMEOBOX_INDEX, TeleonomeConstants.SPERM_HOMEOBOX_INDEX, "");
		return result;
	}

	private static JSONObject dene(JSONArray denes, String name, String deneType, String target) {
		JSONObject dene = new JSONObject();
		dene.put(TeleonomeConstants.DENE_DENE_NAME_ATTRIBUTE, name);
		if (deneType != null) dene.put(TeleonomeConstants.DENE_DENE_TYPE_ATTRIBUTE, deneType);
		dene.put(TeleonomeConstants.SPERM_HOX_DENE_TARGET, target);
		dene.put("DeneWords", new JSONArray());
		denes.put(dene);
		return dene;
	}

	private static void word(JSONObject dene, String name, Object value, String valueType) {
		dene.getJSONArray("DeneWords").put(Utils.createDeneWordJSONObject(name, value, null, valueType, true));
	}

	@Override
	public ArrayList getExternalTeleonomeNames() {
		return null;
	}
}
