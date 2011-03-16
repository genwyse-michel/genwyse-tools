package com.genwyse.tools;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.io.StringBufferInputStream;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Enumeration;
import java.util.LinkedList;
import java.util.Locale;
import java.util.Properties;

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
	 * @param args : paramètres en ligne de commande
	 * 
	 * -conf : fichier de configuration (optionnel)
	 * -user : utilisateur Docubase (optionnel)
	 * -pass : mot de passe Docubase (optionnel)
	 * 
	 * 
	 * 
	 * 
	 */

  private static final Logger logger = Logger.getLogger(Tool.class);
  protected Properties properties = null;
  protected LinkedList<String> files = new LinkedList<String> ();
  protected Parameters toolParameters = null;
  protected String logPrefix = "";
  protected int errorCount = 0;
  protected String configPath = null;

  protected static final String propUser = "user";
  protected static final String propPass = "pass";
  protected static final String propService = "service.access";
  protected static final String propTmp = "tmp";
  protected static final String propLocale = "locale";
  protected static final String propLogPrefix = "log-prefix";
  protected static final String propViewType = "view.type";

  static protected Parameters classParameters = new Parameters (new Parameter[] {
    new Parameter (propLogPrefix, false, "", "Préfixe des logs", false),
  });
  
  // Exemple dans une classe dérivée :
  //   static protected Parameters classParameters = new Parameters (
  //      Tool.classParameters, 
  //      new Parameter[] {
  //        ...
  //      }};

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
    properties.load(stream);
  }
  
	public boolean processArgs (String[] args) throws IOException {
	  boolean res = true;
	  for (int i=0; i<args.length; i++) {
	    String arg = args[i];
	    if ("-conf".equals(arg) && i+1<args.length) {
	      // Lire la config
	      String conf_path = args[++i];
	      readConfig(conf_path);
	    }
	    else if (toolParameters.findOption(arg)!=null) {
        Parameter p = toolParameters.findOption(arg);
        String prop_name = p.getPropertyName();
        properties.setProperty(prop_name, args[++i]);
      }
	    else if ("-help".equals(arg)) {
	      boolean help_all = false;
	      if (i+1<args.length && "all".equals(args[++i])) {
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
	
	public boolean checkProperties () throws ToolException
	{
	  boolean ok = true;
    Enumeration<Parameter> e = toolParameters.elements();
    while (e.hasMoreElements()) {
      Parameter p = e.nextElement();
      if (p.isMandatory()) {
        // Vérifie si la valeur est renseignée
        String pn = p.getPropertyName();
        String pv = properties.getProperty(pn);
        if (properties.getProperty(pn)==null) {
          String mess = "La propriété "+pn + " n'est pas renseignée.";
          throw new ToolException (mess);
        }
        logger.debug(logPrefix+pn+"="+pv);
      }
    }

	  return ok;
	}
	
	public void help () {
	  help (false);
	}
	
	public void help (boolean show_all)
	{
	  System.out.println ("Options :");
	  System.out.println("  -conf : fichier de configuration");
    Enumeration<Parameter> e = toolParameters.elements();
    while (e.hasMoreElements()) {
      Parameter p = e.nextElement();
      if (show_all ||p.isListInHelp()) {
        String mand = "";
        if (p.isMandatory()) {
          mand = " (obligatoire)";
        }
        String def_val = "";
        if (p.getDefault()!=null) {
          def_val = "["+p.getDefault()+"]";
        }
        System.out.println("  "+p.getCommandLineName()+def_val+mand+" : "+p.getHelpText());
      }
    }
	}
	
	public Tool (Parameters parameters, String default_properties_path) throws IOException {
    properties = new Properties (); 
    setParameters (parameters);   
    readConfig (default_properties_path);
    logPrefix = getProperty (propLogPrefix);
}
	
	public Tool (Parameters parameters, Properties default_properties) {
    setParameters (parameters);   
	  properties = (Properties) default_properties.clone();
	}
	
	public Tool () {
	  this (null, new Properties());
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
    logPrefix = getProperty (propLogPrefix);
    return checkProperties ();
	}
	
	public void shutdown () {
	}
	
	public String getProperty (String pn) {
	  if (properties.containsKey(pn)) {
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
  
  public String getLogPrefix() {
    return logPrefix;
  }

  public void setLogPrefix(String logPrefix) {
    this.logPrefix = logPrefix;
  }

  abstract public void execute () throws ToolException;
  
	public static void main(Class<?> tool_class, Parameters tool_parameters, String[] args) {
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
      e.printStackTrace();
    } catch (ToolException e) {
      e.printStackTrace();
    } catch (InstantiationException e) {
      e.printStackTrace();
    } catch (IllegalAccessException e) {
      e.printStackTrace();
    }
    finally {
      logger.info(tool.getLogPrefix() + "Fin du traitement " + fmt.format(new Date()));
      if (tool.errorCount==0) {
        logger.info(tool.getLogPrefix() + "OK");
      }
      else {
        logger.info(tool.getLogPrefix() + "ERREUR");
      }
    }
	}
	
  public static void main(String[] args) {
    main (Tool.class, Tool.classParameters, args);
  }
}
