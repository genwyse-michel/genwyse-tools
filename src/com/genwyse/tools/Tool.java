package com.genwyse.tools;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;

/*
import net.docubase.am.client.exception.AMException;
import net.docubase.appmgt.session.UserSession;
import net.docubase.appmgt.session.UserSessionFactory;
import net.docubase.rheatoolkit.RheaToolkit;
import net.docubase.rheatoolkit.RheaToolkitException;
*/
import org.apache.log4j.Logger;

public abstract class Tool {

	/**
	 * @param args : paramétres en ligne de commande
	 * 
	 * -conf        : fichier de configuration (optionnel)
	 * 
	 */

  private static final Logger logger = Logger.getLogger(Tool.class);
  protected String toolPrefix = ""; // Préfixe des options pour l'outil
  protected Properties properties = null;
  protected LinkedList<String> files = new LinkedList<String> ();
  protected Parameters toolParameters = null;
  protected String logPrefix = "";
  protected int errorCount = 0;
  protected String configPath = null;
  protected Map<String,Boolean> loadedConfigs = new HashMap<String,Boolean>();

  protected static final String propToolPrefix = "tool-prefix";
  protected static final String propLogPrefix = "log-prefix";
  protected static final String propForceError = "force-error";
  protected static final String propListOptions = "list-options";
  
  protected static Parameters classParameters = new Parameters (new Parameter[] {
      new Parameter (propToolPrefix, false, "", "Préfixe des options", false),
      new Parameter (propLogPrefix, false, "", "Préfixe des logs", false),
      new Parameter (propForceError, false, "", "Force la génération d'une erreur pour test", false, 0, "-", null),
      new Parameter (propListOptions, false, null, "Affiche les options", true),
  });
  
  // Exemple dans une classe dérivée :
  //   protected static Parameters classParameters = new Parameters (
  //      Tool.classParameters, 
  //      new Parameter[] {
  //        ...
  //      });
  //   public void execute() throws ToolException {
  //     ...
  //   }
  //   public static void main(String[] args) {
  //     main (Xxxxx.class, Xxxxx.classParameters, args);
  //   }


  public void readConfig (String config_path) throws IOException {
    configPath = config_path;
    File prop_file = new File (config_path);
    InputStream stream = null;
    
    if (prop_file.exists()) {
      stream = new FileInputStream (prop_file);
    }
    else {
      stream = this.getClass().getClassLoader().getResourceAsStream(config_path);
    }
    if (stream!=null) {
      loadedConfigs.put(configPath,Boolean.TRUE);
      Properties otherProperties = new Properties();
      otherProperties.load(stream);
      /*
      for (Object key : otherProperties.keySet()) {
        if (!properties.containsKey(key) || properties.get(key)==null || "".equals(properties.get(key))) {
          properties.put(key,otherProperties.get(key));
        }
      }
      */
      if (otherProperties.containsKey("conf")) {
        String nextConfigPath = otherProperties.getProperty("conf");
        if (!loadedConfigs.containsKey(nextConfigPath)) {
          readConfig(nextConfigPath);
        }
      }
      properties.putAll(otherProperties); // Les premières lues sont prioritaires et écrasent les autres
    }
    else {
      logger.info("Pas de fichier de propriétés "+config_path);
    }
  }
  
  protected String getArgName(String argName) {
    if (!"".equals(toolPrefix)) {
      String optionPrefix = "-"+toolPrefix + "-";
      if (argName.startsWith(optionPrefix)) {
        return "-" + argName.substring(optionPrefix.length());
      }
    }
    return argName;
  }
  
 
	public boolean processArgs (String[] args) throws IOException {
	  boolean res = true;
	  List<String> args_collection = Arrays.asList(args);
	  for (ListIterator<String> i=args_collection.listIterator(); i.hasNext();) {
	    String arg = i.next();
	    String argName = getArgName(arg);
	    if ("-conf".equals(argName) && i.hasNext()) {
	      // Lire la config
	      String conf_path = i.next();
	      readConfig(conf_path);
	    }
	    else if (toolParameters.findOption(argName)!=null) {
        Parameter p = toolParameters.findOption(argName);
        String prop_name = getPropertyName(p.getPropertyName());
        String property_value = p.parseValue(i, toolParameters);
        properties.setProperty(prop_name, property_value);
      }
	    else if ("-help".equals(arg)) {
	      boolean help_all = false;
	      if (i.hasNext() && "all".equals(i.next())) {
	        help_all = true;
	      }
	      help (help_all);
	      System.exit (1);
	    }
	    else {
	      files.add(arg);
	    }
	  }
	  
	  
	  return res;
	}
	
  public String getOptioname(String propertyName) {
    if (!"".equals(toolPrefix)) {
      propertyName = "-" + toolPrefix + "-" + propertyName;
    }
    else {
      propertyName = "-" + propertyName;;
    }
    return propertyName;
  }
  
	public String getPropertyName(String propertyName) {
	  if (!"".equals(toolPrefix)) {
	    propertyName = toolPrefix + "." + propertyName;
	  }
	  return propertyName;
	}
	
	public boolean checkProperties () throws ToolException
	{
	  boolean ok = true;
    Enumeration<Parameter> e = toolParameters.elements();
    while (e.hasMoreElements()) {
      Parameter p = e.nextElement();
      String pn = p.getPropertyName();
      String pv = getProperty(pn);
      if (p.isMandatory()) {
        // Vérifie si la valeur est renseignée
        if (pv==null) {
          String mess = "La propriété "+pn + " n'est pas renseignée.";
          throw new ToolException (mess);
        }
      }
      if (pv!=null) {
        logger.debug(logPrefix+pn+"="+pv);
        // Vérifie si la valeur est OK
        if (!p.checkValue(pv)) {
          String mess = "La propriété "+pn + " a une valeur non prévue:"+pv;
          throw new ToolException (mess);
        }
      }
      
    }

	  return ok;
	}
	
	public void help () {
	  help (false);
	}
	
	public void help (boolean showAll) {
	  help(true, showAll);
	}
	
	public void help (boolean withHeader, boolean showAll)
	{
	  if (withHeader) {
	    System.out.println ("Options :");
	    System.out.println("  " + getOptioname("conf") + " : fichier de configuration");
	  }
	  
    Enumeration<Parameter> e = toolParameters.elements();
    while (e.hasMoreElements()) {
      Parameter p = e.nextElement();
      if (showAll ||p.isListInHelp()) {
        String mand = "";
        if (p.isMandatory()) {
          mand = " (obligatoire)";
        }
        String def_val = "";
        if (p.getDefault()!=null) {
          def_val = "["+p.getDefault()+"]";
        }
        
        System.out.println("  "+getOptioname(p.getPropertyName())+def_val+mand+" : "+p.getHelpText());
      }
    }
	}
	
	public void logOptions(Logger logger) {
	  TreeSet<String> sortedOptionKeys = new TreeSet<String>();
	  for (Object key: properties.keySet()) {
	    sortedOptionKeys.add(key.toString());
	  }
    logger.info("Liste des options:");
	  for (String key: sortedOptionKeys) {
	    logger.info("  "+key+" = "+properties.getProperty(key));
	  }
	  
	}
	
	public Tool (String toolPrefix, Parameters parameters, String default_properties_path) throws IOException {
    properties = new Properties (); 
    setToolPrefix(toolPrefix);
    
    setParameters (parameters);   
    readConfig (default_properties_path);
    logPrefix = getProperty (propLogPrefix);
  } 
	
	public Tool (String toolPrefix, Parameters parameters, Properties defaultProperties) {
    properties = (Properties) defaultProperties.clone();
	  setToolPrefix(toolPrefix);
    setParameters (parameters);   
	}
	
  public Tool (Parameters parameters, String default_properties_path) throws IOException {
    this ("", parameters, default_properties_path);
  }
  
  public Tool (Parameters parameters, Properties defaultProperties) {
    this("", parameters, defaultProperties);
  }
  
	public Tool () {
	  this ("", null, new Properties());
	}
	public String getToolPrefix() {
	  return toolPrefix;
	}
	
	public void setToolPrefix(String toolPrefix) {
	  if (!"".equals(toolPrefix) && !this.toolPrefix.equals(toolPrefix)) {
	    this.toolPrefix = toolPrefix;
	  }
	}
	
	public void setParameters (Parameters parameters)
	{
    toolParameters = parameters;
    if (toolParameters != null) {
      // Initialise les props non obligatoires avec valeur par défaut
      Enumeration<Parameter> i = parameters.elements();
      while (i.hasMoreElements()) {
        Parameter p = i.nextElement();
        if (!p.isMandatory() && p.getDefault()!=null) {
          properties.setProperty(p.getPropertyName(), p.getDefault());
        }
      }
    }
	}
	
	public Parameter getParameter (String param_name)
	{
	  return classParameters.findProperty(param_name);
	}
	
	public boolean initialize (String [] args) throws ToolException, IOException {
    if (args!=null) {
      processArgs(args);
    }
    if (configPath==null) {
      // Pas de config spécifiée, on essaie une config par défaut
      String class_path = getClass().getName();
      String [] class_info = class_path.split("\\.");
      String class_name = class_info[class_info.length-1];
      readConfig (class_name + ".properties");
    }
    // Préfixe des options
    setToolPrefix(getProperty(propToolPrefix));
    
    logPrefix = getProperty (propLogPrefix);
    return checkProperties ();
	}
	
	public void shutdown () {
	}
	
	public String getProperty (String pn) {
	  String prefixedProperty = getPropertyName(pn);
    if (properties.containsKey(prefixedProperty)) {
      return properties.getProperty(prefixedProperty);
    }
    else if (properties.containsKey(pn)) {
	    return properties.getProperty(pn);
	  }
	  else {
	    return null;
	  }
	}
	
  public boolean getBooleanProperty(String pn)
  {
    String prop_text = getProperty(pn);
    if (prop_text==null) {
      return false;
    }
    else {
      prop_text = prop_text.toLowerCase();
      if ("1".equals(prop_text) || "true".equals(prop_text)) {
        return true;
      }
      else return false;
    }
  }
  
  public int getIntegerProperty(String pn)
  {
    String prop_text = getProperty(pn);
    if (prop_text==null) {
      return 0;
    }
    else {
      return Integer.parseInt(prop_text);
    }
  }
  
  public float getFloatProperty(String pn)
  {
    String prop_text = getProperty(pn);
    if (prop_text==null) {
      return 0;
    }
    else {
      return Float.parseFloat(prop_text);
    }
  }
  
  public String getLogPrefix() {
    return logPrefix;
  }

  public void setLogPrefix(String logPrefix) {
    this.logPrefix = logPrefix;
  }

  abstract public void execute () throws ToolException;
  
	public static void main(Class<?> tool_class, Parameters tool_parameters, String[] args) throws ToolException
	{
    DateFormat fmt = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
    Tool tool = null;
    try {
      Class<? extends Tool> c = tool_class.asSubclass(Tool.class);
      tool = c.newInstance();
      tool.setParameters (tool_parameters);
      if (tool.initialize(args)) {
        logger.info(tool.getLogPrefix() + "Début du traitement " + fmt.format(new Date()));
        tool.execute ();
      }
    } catch (IOException e) {
      tool.errorCount++;
      e.printStackTrace();
    } catch (InstantiationException e) {
      e.printStackTrace();
    } catch (IllegalAccessException e) {
      e.printStackTrace();
    } catch (ToolException e) {
      tool.errorCount++;
      throw e;
    } catch (Exception e) {
      tool.errorCount++;
      e.printStackTrace();
    }
    finally {
      if (tool!=null) { // Quand on peut récupérer des infos dans tool
        // Pour forcer une erreur en test d'intégration
        if (tool.getBooleanProperty(propForceError)) {
          logger.error("Erreur forcée par "+propForceError);
          tool.errorCount++;
        }
        logger.info(tool.getLogPrefix() + "Fin du traitement " + fmt.format(new Date()));
        if (tool.errorCount==0) {
          logger.info(tool.getLogPrefix() + "OK");
        }
        else {
          logger.info(tool.getLogPrefix() + "ERREUR");
        }
      }
      else {
        logger.fatal("L'outil n'a pas pu être initialisé");
      }
    }
	}
	
  public static void main(String[] args) {
    try {
      main (Tool.class, Tool.classParameters, args);
    } catch (ToolException e) {
      e.printStackTrace();
    }
  }
}
