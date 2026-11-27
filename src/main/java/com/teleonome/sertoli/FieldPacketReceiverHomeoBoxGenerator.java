package com.teleonome.sertoli;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

import org.apache.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import com.teleonome.framework.TeleonomeConstants;
import com.teleonome.framework.denome.Identity;
import com.teleonome.framework.utils.Utils;

/**
 * Field Packet Receiver (2026-11-27): the homeobox for framework's FieldPacketReceiverMicroController, built the
 * same way as SFTPPublisherHomeoBoxGenerator -
 *   - the microcontroller dene, its Config Parameter List and one dene per config parameter;
 *   - the actuator "Field Packet Receiver Actuator" and its action list;
 *   - the post-pulse action "Field Packet Receiver Prepare Ingest", whose true expression raises the command
 *     "Ingest Field Packets";
 *   - the action "Field Packet Receiver Ingest", run by the mutation;
 *   - the sperm action that creates the State mutation "Ingest Field Packets" (Immediate), whose Actions To
 *     Execute are the actuator and "Field Packet Receiver Ingest".
 * The Async Cycle (MappedBusThread) runs the mutation's command, so packets received at any time are ingested
 * there; the receiver's listener receives them independently of both cycles.
 */
public class FieldPacketReceiverHomeoBoxGenerator extends HomeboxGenerator {

	Logger logger;

	public static final String CONTROLLER_NAME = "Field Packet Receiver Controller";
	public static final String CLASS_NAME = "com.teleonome.framework.microcontroller.fieldpacketreceiver.FieldPacketReceiverMicroController";
	public static final String COMMAND = "Ingest Field Packets";   // FieldPacketReceiverWriter.COMMAND_INGEST
	public static final String MUTATION_NAME = "Ingest Field Packets";
	public static final String CONFIG_DENE_PREFIX = "Field Packet Receiver ";  // FieldPacketSettings.CONFIG_DENE_PREFIX

	public JSONObject process(String teleonomeName, JSONObject homeboxSourceDataElement, int currentActionIndex, ArrayList externalDataDenesCreated) {
		logger = Logger.getLogger(getClass());
		int nextActionValue = currentActionIndex;
		String homeBoxName = homeboxSourceDataElement.getString("Homeobox Name");
		int processingQueuePosition = homeboxSourceDataElement.getInt("Processing Queue Position");
		int listenPort = homeboxSourceDataElement.optInt("Listen Port", 8095);
		String directory = homeboxSourceDataElement.optString("Field Packets Directory", "/home/pi/Teleonome/FieldPackets");
		String acceptedTypes = homeboxSourceDataElement.optString("Accepted Packet Types", "SoilVisit");
		String secretFile = homeboxSourceDataElement.optString("Secret File", "");
		int maximumMegabytes = homeboxSourceDataElement.optInt("Maximum Packet Megabytes", 20);
		int prepareEvaluationPosition = homeboxSourceDataElement.optInt("Prepare Evaluation Position", 1);
		int ingestEvaluationPosition = homeboxSourceDataElement.optInt("Ingest Evaluation Position", 5);

		JSONObject homeBoxProcessingResultJSONObject = new JSONObject();
		JSONObject homeBoxJSONObject = new JSONObject();
		homeBoxProcessingResultJSONObject.put("Homeobox", homeBoxJSONObject);
		JSONArray actionJSONArray = new JSONArray();
		homeBoxProcessingResultJSONObject.put("Actions", actionJSONArray);
		homeBoxJSONObject.put("Name", homeBoxName);
		JSONArray denesJSONArray = new JSONArray();
		homeBoxJSONObject.put("Denes", denesJSONArray);

		//
		// the metadata dene
		//
		JSONObject metaDataDene = new JSONObject();
		denesJSONArray.put(metaDataDene);
		metaDataDene.put(TeleonomeConstants.SPERM_HOX_DENE_TARGET, "");
		metaDataDene.put(TeleonomeConstants.DENE_DENE_NAME_ATTRIBUTE, "Meta Data");
		metaDataDene.put(TeleonomeConstants.DENE_DENE_TYPE_ATTRIBUTE, TeleonomeConstants.SPERM_DENE_TYPE_HOMEOBOX_METADATA);
		SimpleDateFormat dateFormat = new SimpleDateFormat(TeleonomeConstants.SPERM_DATE_FORMAT);
		JSONArray deneWordsJSONArray = new JSONArray();
		metaDataDene.put("DeneWords", deneWordsJSONArray);
		JSONObject deneword = Utils.createDeneWordJSONObject("Created On", dateFormat.format(new Date()), null, TeleonomeConstants.DATATYPE_DENE_POINTER, true);
		deneWordsJSONArray.put(deneword);
		deneword = Utils.createDeneWordJSONObject("Description", "Receives field packets (zip + manifest.json) and, in the Async Cycle, checks their TOTP codes through the mother microcontroller and ingests them", null, TeleonomeConstants.DATATYPE_STRING, true);
		deneWordsJSONArray.put(deneword);

		//
		// the microcontroller dene
		//
		JSONObject microControllerDeneJSONObject = new JSONObject();
		denesJSONArray.put(microControllerDeneJSONObject);
		JSONArray microControllerDeneWordsJSONArray = new JSONArray();
		microControllerDeneJSONObject.put(TeleonomeConstants.DENE_DENE_TYPE_ATTRIBUTE, TeleonomeConstants.DENE_TYPE_MICROCONTROLLER);
		microControllerDeneJSONObject.put("DeneWords", microControllerDeneWordsJSONArray);
		String componentsDeneChainTargetPointer = new Identity("Egg", TeleonomeConstants.NUCLEI_INTERNAL, TeleonomeConstants.DENECHAIN_COMPONENTS).toString();
		microControllerDeneJSONObject.put(TeleonomeConstants.DENE_DENE_NAME_ATTRIBUTE, CONTROLLER_NAME);
		microControllerDeneJSONObject.put(TeleonomeConstants.SPERM_HOX_DENE_TARGET, componentsDeneChainTargetPointer);

		deneword = Utils.createDeneWordJSONObject("Processing Queue Position", processingQueuePosition, null, TeleonomeConstants.DATATYPE_INTEGER, true);
		microControllerDeneWordsJSONArray.put(deneword);
		deneword = Utils.createDeneWordJSONObject(CONTROLLER_NAME + " Class Name", CLASS_NAME, null, TeleonomeConstants.DATATYPE_STRING, true);
		deneword.put(TeleonomeConstants.DENEWORD_DENEWORD_TYPE_ATTRIBUTE, TeleonomeConstants.DENEWORD_TYPE_MICROCONTROLLER_PROCESSING_CLASSNAME);
		microControllerDeneWordsJSONArray.put(deneword);
		deneword = Utils.createDeneWordJSONObject(TeleonomeConstants.CODON, CONTROLLER_NAME, null, TeleonomeConstants.DATATYPE_STRING, true);
		microControllerDeneWordsJSONArray.put(deneword);
		String configParamDeneName = CONTROLLER_NAME + " Config Parameter List";
		String configParamListPointer = new Identity("Egg", TeleonomeConstants.NUCLEI_INTERNAL, TeleonomeConstants.DENECHAIN_COMPONENTS, configParamDeneName).toString();
		deneword = Utils.createDeneWordJSONObject(configParamDeneName, configParamListPointer, null, TeleonomeConstants.DATATYPE_STRING, true);
		deneword.put(TeleonomeConstants.DENEWORD_DENEWORD_TYPE_ATTRIBUTE, TeleonomeConstants.DENEWORD_TYPE_MICROCONTROLLER_CONFIG_PARAM_LIST);
		microControllerDeneWordsJSONArray.put(deneword);

		//
		// the Config Parameter List and one dene per parameter (FieldPacketSettings reads them by name)
		//
		JSONObject configParamListDene = new JSONObject();
		denesJSONArray.put(configParamListDene);
		JSONArray configParamListWords = new JSONArray();
		configParamListDene.put("DeneWords", configParamListWords);
		configParamListDene.put(TeleonomeConstants.SPERM_HOX_DENE_TARGET, componentsDeneChainTargetPointer);
		configParamListDene.put(TeleonomeConstants.DENE_DENE_NAME_ATTRIBUTE, configParamDeneName);
		configParamListDene.put(TeleonomeConstants.DENE_DENE_TYPE_ATTRIBUTE, TeleonomeConstants.DENE_TYPE_MICROCONTROLLER_CONFIG_PARAMETER_LIST);
		deneword = Utils.createDeneWordJSONObject(TeleonomeConstants.CODON, CONTROLLER_NAME, null, TeleonomeConstants.DATATYPE_STRING, true);
		configParamListWords.put(deneword);

		Object[][] params = {
				{ "Listen Port", listenPort, TeleonomeConstants.DATATYPE_INTEGER },
				{ "Field Packets Directory", directory, TeleonomeConstants.DATATYPE_STRING },
				{ "Accepted Packet Types", acceptedTypes, TeleonomeConstants.DATATYPE_STRING },
				{ "Secret File", secretFile, TeleonomeConstants.DATATYPE_STRING },
				{ "Maximum Packet Megabytes", maximumMegabytes, TeleonomeConstants.DATATYPE_INTEGER },
				{ "Processing Queue Position", processingQueuePosition, TeleonomeConstants.DATATYPE_INTEGER } };
		for (Object[] p : params) {
			// the dene is "Field Packet Receiver <parameter>": Internal:Components is shared, and SFTPPublisher already
			// has a "Processing Queue Position" dene there. Its deneword is the bare parameter name.
			String name = (String) p[0];
			String pointer = new Identity("Egg", TeleonomeConstants.NUCLEI_INTERNAL, TeleonomeConstants.DENECHAIN_COMPONENTS, CONFIG_DENE_PREFIX + name).toString();
			deneword = Utils.createDeneWordJSONObject(name, pointer, null, TeleonomeConstants.DATATYPE_DENE_POINTER, true);
			deneword.put(TeleonomeConstants.DENEWORD_DENEWORD_TYPE_ATTRIBUTE, TeleonomeConstants.DENE_TYPE_MICROCONTROLLER_CONFIG_PARAMETER);
			configParamListWords.put(deneword);
			denesJSONArray.put(getConfigParamDene(componentsDeneChainTargetPointer, name, p[1], (String) p[2]));
		}

		//
		// the actuator, its action list and the two actions
		//
		String actuatorName = "Field Packet Receiver Actuator";
		String actionInPulseName = "Field Packet Receiver Prepare Ingest";
		String actionByMutationName = "Field Packet Receiver Ingest";
		String actuatorActionList = "Field Packet Receiver Actuator Actions";
		String actuatorsDeneChainPointer = new Identity("Egg", TeleonomeConstants.NUCLEI_INTERNAL, TeleonomeConstants.DENECHAIN_ACTUATORS).toString();

		JSONObject actuatorDene = new JSONObject();
		denesJSONArray.put(actuatorDene);
		JSONArray actuatorDeneWordsJSONArray = new JSONArray();
		actuatorDene.put("DeneWords", actuatorDeneWordsJSONArray);
		actuatorDene.put(TeleonomeConstants.DENE_NAME_ATTRIBUTE, actuatorName);
		actuatorDene.put(TeleonomeConstants.DENE_DENE_TYPE_ATTRIBUTE, TeleonomeConstants.DENE_TYPE_ACTUATOR);
		actuatorDene.put(TeleonomeConstants.SPERM_HOX_DENE_TARGET, actuatorsDeneChainPointer);

		String microControllerPointer = new Identity("Egg", TeleonomeConstants.NUCLEI_INTERNAL, TeleonomeConstants.DENECHAIN_COMPONENTS, CONTROLLER_NAME).toString();
		deneword = Utils.createDeneWordJSONObject("Pointer to Microcontroller", microControllerPointer, null, TeleonomeConstants.DATATYPE_DENE_POINTER, true);
		deneword.put(TeleonomeConstants.DENEWORD_DENEWORD_TYPE_ATTRIBUTE, TeleonomeConstants.DENEWORD_TYPE_ACTUATOR_MICROCONTROLLER_POINTER);
		actuatorDeneWordsJSONArray.put(deneword);
		nextActionValue++;
		deneword = Utils.createDeneWordJSONObject(TeleonomeConstants.DENEWORD_EXECUTION_POSITION, nextActionValue, null, TeleonomeConstants.DATATYPE_INTEGER, true);
		actuatorDeneWordsJSONArray.put(deneword);
		deneword = Utils.createDeneWordJSONObject(TeleonomeConstants.DENEWORD_ACTIVE, true, null, TeleonomeConstants.DATATYPE_BOOLEAN, true);
		actuatorDeneWordsJSONArray.put(deneword);
		deneword = Utils.createDeneWordJSONObject(TeleonomeConstants.CODON, actuatorName, null, TeleonomeConstants.DATATYPE_STRING, true);
		actuatorDeneWordsJSONArray.put(deneword);
		String actuatorActionsPointer = new Identity("Egg", TeleonomeConstants.NUCLEI_INTERNAL, TeleonomeConstants.DENECHAIN_ACTUATORS, actuatorActionList).toString();
		deneword = Utils.createDeneWordJSONObject(actuatorActionsPointer, actuatorActionsPointer, null, TeleonomeConstants.DATATYPE_DENE_POINTER, true);
		deneword.put(TeleonomeConstants.DENEWORD_DENEWORD_TYPE_ATTRIBUTE, TeleonomeConstants.DENE_TYPE_ACTION_LIST);
		actuatorDeneWordsJSONArray.put(deneword);

		JSONObject actionListDene = new JSONObject();
		denesJSONArray.put(actionListDene);
		JSONArray actionListDeneWordsJSONArray = new JSONArray();
		actionListDene.put("DeneWords", actionListDeneWordsJSONArray);
		actionListDene.put(TeleonomeConstants.DENE_NAME_ATTRIBUTE, actuatorActionList);
		actionListDene.put(TeleonomeConstants.DENE_DENE_TYPE_ATTRIBUTE, TeleonomeConstants.DENE_TYPE_ACTION_LIST);
		actionListDene.put(TeleonomeConstants.SPERM_HOX_DENE_TARGET, actuatorsDeneChainPointer);
		String actionPointer = new Identity("Egg", TeleonomeConstants.NUCLEI_INTERNAL, TeleonomeConstants.DENECHAIN_ACTUATORS, actionInPulseName).toString();
		deneword = Utils.createDeneWordJSONObject(actuatorActionList, actionPointer, null, TeleonomeConstants.DATATYPE_DENE_POINTER, true);
		deneword.put(TeleonomeConstants.DENEWORD_DENEWORD_TYPE_ATTRIBUTE, TeleonomeConstants.DENEWORD_TYPE_ACTION);
		actionListDeneWordsJSONArray.put(deneword);
		deneword = Utils.createDeneWordJSONObject(TeleonomeConstants.CODON, actuatorName, null, TeleonomeConstants.DATATYPE_STRING, true);
		actionListDeneWordsJSONArray.put(deneword);

		// the post-pulse action: every pulse, raise the command that runs the mutation
		denesJSONArray.put(actionDene(actionInPulseName, actuatorName, actuatorsDeneChainPointer, prepareEvaluationPosition, true));
		// the action the mutation runs: its command reaches FieldPacketReceiverWriter
		denesJSONArray.put(actionDene(actionByMutationName, actuatorName, actuatorsDeneChainPointer, ingestEvaluationPosition, false));

		//
		// the sperm action that creates the mutation
		//
		JSONObject actionDene = new JSONObject();
		actionJSONArray.put(actionDene);
		JSONArray actionsDeneWordsJSONArray = new JSONArray();
		actionDene.put("DeneWords", actionsDeneWordsJSONArray);
		actionDene.put(TeleonomeConstants.DENE_NAME_ATTRIBUTE, MUTATION_NAME);
		actionDene.put(TeleonomeConstants.DENE_DENE_TYPE_ATTRIBUTE, TeleonomeConstants.SPERM_DENE_TYPE_CREATE_MUTATION);
		String mutationsPointer = new Identity("Egg", TeleonomeConstants.SPERM_HYPOTHALAMUS_MUTATIONS).toString();
		actionDene.put(TeleonomeConstants.SPERM_HOX_DENE_TARGET, mutationsPointer);
		deneword = Utils.createDeneWordJSONObject(TeleonomeConstants.DENEWORD_ACTIVE, true, null, TeleonomeConstants.DATATYPE_BOOLEAN, true);
		actionsDeneWordsJSONArray.put(deneword);
		nextActionValue++;
		deneword = Utils.createDeneWordJSONObject(TeleonomeConstants.SPERM_ACTION_DENEWORD_EXECUTION_POSITION, nextActionValue, null, TeleonomeConstants.DATATYPE_INTEGER, true);
		actionsDeneWordsJSONArray.put(deneword);
		deneword = Utils.createDeneWordJSONObject(TeleonomeConstants.SPERM_ACTION_DENEWORD_EXECUTION_POINT, TeleonomeConstants.SPERM_ACTION_DENEWORD_EXECUTION_POINT_PRE_HOMEBOX, null, TeleonomeConstants.DATATYPE_INTEGER, true);
		actionsDeneWordsJSONArray.put(deneword);
		deneword = Utils.createDeneWordJSONObject(TeleonomeConstants.SPERM_ACTION_DENEWORD_MUTATION_NAME, MUTATION_NAME, null, TeleonomeConstants.DATATYPE_STRING, true);
		actionsDeneWordsJSONArray.put(deneword);
		deneword = Utils.createDeneWordJSONObject(TeleonomeConstants.MUTATION_TYPE_ATTRIBUTE, TeleonomeConstants.MUTATION_TYPE_STATE, null, TeleonomeConstants.DATATYPE_STRING, true);
		actionsDeneWordsJSONArray.put(deneword);
		deneword = Utils.createDeneWordJSONObject("Execution Mode", TeleonomeConstants.MUTATION_EXECUTION_MODE_IMMEDIATE, null, TeleonomeConstants.DATATYPE_STRING, true);
		actionsDeneWordsJSONArray.put(deneword);

		//
		// the mutation's Actions To Execute: the actuator and the ingest action
		//
		String mutationActionDeneTargetPointer = new Identity("Egg", MUTATION_NAME, "Actions To Execute").toString();
		JSONObject mutationActionDene = new JSONObject();
		denesJSONArray.put(mutationActionDene);
		JSONArray mutationActionDeneWords = new JSONArray();
		mutationActionDene.put(TeleonomeConstants.DENE_NAME_ATTRIBUTE, MUTATION_NAME);
		mutationActionDene.put("DeneWords", mutationActionDeneWords);
		mutationActionDene.put(TeleonomeConstants.SPERM_HOX_DENE_TARGET, mutationActionDeneTargetPointer);
		mutationActionDene.put(TeleonomeConstants.DENE_DENE_TYPE_ATTRIBUTE, TeleonomeConstants.DENE_TYPE_ACTION_LIST);
		String mutationActuatorPointer = new Identity("Egg", TeleonomeConstants.NUCLEI_INTERNAL, TeleonomeConstants.DENECHAIN_ACTUATORS, actuatorName).toString();
		deneword = Utils.createDeneWordJSONObject(actuatorName, mutationActuatorPointer, null, TeleonomeConstants.DATATYPE_DENE_POINTER, true);
		deneword.put(TeleonomeConstants.DENEWORD_DENEWORD_TYPE_ATTRIBUTE, TeleonomeConstants.DENEWORD_TYPE_ACTUATOR_POINTER);
		mutationActionDeneWords.put(deneword);
		String mutationActionPointer = new Identity("Egg", TeleonomeConstants.NUCLEI_INTERNAL, TeleonomeConstants.DENECHAIN_ACTUATORS, actionByMutationName).toString();
		deneword = Utils.createDeneWordJSONObject(actionByMutationName, mutationActionPointer, null, TeleonomeConstants.DATATYPE_DENE_POINTER, true);
		deneword.put(TeleonomeConstants.DENEWORD_DENEWORD_TYPE_ATTRIBUTE, TeleonomeConstants.DENEWORD_TYPE_ACTION);
		mutationActionDeneWords.put(deneword);

		//
		// the homeobox index dene
		//
		JSONObject homeoboxDene = new JSONObject();
		homeoboxDene.put(TeleonomeConstants.SPERM_HOX_DENE_TARGET, "");
		homeoboxDene.put(TeleonomeConstants.DENE_DENE_NAME_ATTRIBUTE, TeleonomeConstants.SPERM_HOMEOBOX_INDEX);
		homeoboxDene.put(TeleonomeConstants.DENE_DENE_TYPE_ATTRIBUTE, TeleonomeConstants.SPERM_HOMEOBOX_INDEX);
		deneWordsJSONArray = new JSONArray();
		homeoboxDene.put("DeneWords", deneWordsJSONArray);
		for (int i = 0; i < denesJSONArray.length(); i++) {
			String deneName = denesJSONArray.getJSONObject(i).getString(TeleonomeConstants.DENE_DENE_NAME_ATTRIBUTE);
			String deneType = denesJSONArray.getJSONObject(i).optString(TeleonomeConstants.DENE_DENE_TYPE_ATTRIBUTE, "");
			if (!deneName.equals("Meta Data") && !deneType.equals(TeleonomeConstants.SPERM_DENE_TYPE_DENEWORD_CARRIER)
					&& !deneType.equals(TeleonomeConstants.SPERM_DENE_TYPE_DENEWORD_REMOVER)) {
				String denePointer = "@Sperm:Hypothalamus:" + homeBoxName + ":" + deneName;
				deneword = Utils.createDeneWordJSONObject(deneName, denePointer, null, TeleonomeConstants.DATATYPE_DENE_POINTER, true);
				deneword.put(TeleonomeConstants.DENEWORD_DENEWORD_TYPE_ATTRIBUTE, TeleonomeConstants.DENEWORD_TYPE_HOX_DENE_POINTER);
				deneWordsJSONArray.put(deneword);
			}
		}
		denesJSONArray.put(homeoboxDene);
		return homeBoxProcessingResultJSONObject;
	}

	// An action dene of the actuator, as in SFTPPublisherHomeoBoxGenerator; postPulse: the pulse runs it after
	// each pulse (the "Prepare" one), otherwise only the mutation does.
	private JSONObject actionDene(String name, String actuatorName, String actuatorsDeneChainPointer, int evaluationPosition, boolean postPulse) {
		JSONObject dene = new JSONObject();
		JSONArray words = new JSONArray();
		dene.put("DeneWords", words);
		dene.put(TeleonomeConstants.DENE_NAME_ATTRIBUTE, name);
		dene.put(TeleonomeConstants.DENE_DENE_TYPE_ATTRIBUTE, TeleonomeConstants.DENE_TYPE_ACTION);
		dene.put(TeleonomeConstants.SPERM_HOX_DENE_TARGET, actuatorsDeneChainPointer);
		words.put(Utils.createDeneWordJSONObject(TeleonomeConstants.CODON, actuatorName, null, TeleonomeConstants.DATATYPE_STRING, true));
		if (postPulse) {
			words.put(Utils.createDeneWordJSONObject(TeleonomeConstants.DENEWORD_ACTION_EXECUTION_POINT, TeleonomeConstants.DENEWORD_ACTION_EXECUTION_POINT_POST_PULSE, null, TeleonomeConstants.DATATYPE_STRING, true));
		}
		words.put(Utils.createDeneWordJSONObject(TeleonomeConstants.DENEWORD_ACTIVE, true, null, TeleonomeConstants.DATATYPE_BOOLEAN, true));
		words.put(Utils.createDeneWordJSONObject(TeleonomeConstants.EVALUATION_POSITION, evaluationPosition, null, TeleonomeConstants.DATATYPE_INTEGER, true));
		words.put(Utils.createDeneWordJSONObject(TeleonomeConstants.DENEWORD_ACTUATOR_COMMAND_CODE_TRUE_EXPRESSION, COMMAND, null, TeleonomeConstants.DATATYPE_STRING, true));
		words.put(Utils.createDeneWordJSONObject(TeleonomeConstants.DENEWORD_EXPRESSION, "1==1", null, TeleonomeConstants.DATATYPE_STRING, true));
		words.put(Utils.createDeneWordJSONObject(TeleonomeConstants.DENEWORD_CODE_TYPE, TeleonomeConstants.TELEONOME_SECURITY_CODE, null, TeleonomeConstants.DATATYPE_STRING, true));
		return dene;
	}

	private JSONObject getConfigParamDene(String componentsDeneChainTargetPointer, String configName, Object configValue, String valueType) {
		JSONObject dene = new JSONObject();
		JSONArray words = new JSONArray();
		dene.put("DeneWords", words);
		dene.put(TeleonomeConstants.SPERM_HOX_DENE_TARGET, componentsDeneChainTargetPointer);
		dene.put(TeleonomeConstants.DENE_DENE_NAME_ATTRIBUTE, CONFIG_DENE_PREFIX + configName);
		words.put(Utils.createDeneWordJSONObject(TeleonomeConstants.CODON, CONTROLLER_NAME, null, TeleonomeConstants.DATATYPE_STRING, true));
		words.put(Utils.createDeneWordJSONObject(configName, configValue, null, valueType, true));
		return dene;
	}

	@Override
	public ArrayList getExternalTeleonomeNames() {
		return null;
	}
}
