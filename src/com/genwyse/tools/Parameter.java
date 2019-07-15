package com.genwyse.tools;

import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Parameter {
  private String commandLineName;
  private String propertyName;
  private String defaultValue;
  private boolean isMandatory;
  private String helpText;
  private boolean listInHelp;
  private String commandLinePrefix;
  private int valueCount;
  private Pattern pattern = null;
  
  private static String defaultCommandLinePrefix = "-";
  private static final char listSeparatorChar = ',';
  private static final String listSeparator = "" + listSeparatorChar;
  private static final char quoteChar = '\\';
  private static final String quotedListSeparatorRegex = "" + quoteChar + quoteChar + listSeparator;
  private static final String quoteRegex = "" + quoteChar + quoteChar;
  private static final String quotedRegex = "" + quoteChar + quoteChar + quoteChar + quoteChar;
  
  public Parameter(String prop_name, boolean is_mandatory, String default_value, String help_text) {
    this (prop_name, is_mandatory, default_value, help_text, true);
  }
  
  public Parameter(String prop_name, boolean is_mandatory, String default_value, String help_text, boolean list_in_help) {
	  this(prop_name, is_mandatory, default_value, help_text, list_in_help, 1, null, null);
  }
  public Parameter(String prop_name, boolean is_mandatory, String default_value, String help_text, boolean list_in_help, int value_count, String cmdline_prefix, String value_pattern) {
    commandLinePrefix = cmdline_prefix == null ? defaultCommandLinePrefix : cmdline_prefix;
    commandLineName = commandLinePrefix + prop_name.replaceAll("\\.", "-");
    propertyName = prop_name;
    defaultValue = default_value;
    isMandatory = is_mandatory;
    helpText = help_text;
    listInHelp = list_in_help;
    valueCount = value_count;
    if (value_pattern!=null) {
      pattern = Pattern.compile(value_pattern);
    }
  }
  
  public boolean isListInHelp() {
    return listInHelp;
  }

  public boolean isMandatory ()
  {
    return isMandatory;
  }
  
  public String getDefault ()
  {
    return defaultValue;
  }
  
  public Object getHelpText ()
  {
    return helpText;
  }
  
  public String getPropertyName ()
  {
    return propertyName;
  }
  
  public String getCommandLineName ()
  {
    return commandLineName;
  }
  
  public Matcher getMatcher (String value)
  {
    if (pattern==null) {
      Pattern whatever = Pattern.compile ("[.\n]*");
      return whatever.matcher(value);
    }
    return pattern.matcher (value);
  }
  
  public boolean checkValue (String value)
  {
    if (pattern==null) {
      return true;
    }
    else {
      // Valeur simple
      if (valueCount==1) {
        Matcher m = pattern.matcher(value);
        return m.matches();
      }
      else if (valueCount==0) {
        // On n'a pas à tester la valeur, il ne doit pas y en avoir
        return true;
      }
      else {
        List<String> values = unquoteList(value);
        for (Iterator<String> i=values.iterator(); i.hasNext();) {
          String s = i.next();
          Matcher m = pattern.matcher(s);
          if (!m.matches()) {
            return false;
          }
        }
        return true;
      }
    }
  }
  
  //private static String quote (String s)
  //{
  //  return "\"" + s.replaceAll("\\\\", "\\\\\\\\").replaceAll("\"", "\\\\\"") + "\"";
  //}
  private static String quoteListSeparator (String s)
  {
    if (s == null) {
      return null;
    }
    return s.replaceAll(quoteRegex, quotedRegex).replaceAll(listSeparator, quotedListSeparatorRegex);
  }
  // Découpe la propriété en liste
  //  "..." "..."
  public static List<String> unquoteList (String s)
  {
    LinkedList<String> result = new LinkedList<String> ();
    if (s == null) {
      return result;
    }
    StringBuilder current_value = null;
    
    for (int i=0; i<s.length(); i++) {
      if (current_value==null) current_value = new StringBuilder();
      char c = s.charAt(i);
      if (c==quoteChar) {
        // Gère les échappements
        i++;
        if (i<s.length()) {
          current_value.append(s.charAt(i));
        }
        else {
          current_value.append(c);
        }
      }
      else if (c==listSeparatorChar) {
        // Coupe la liste ici
        result.add(current_value.toString());
        current_value = new StringBuilder();
      }
      else {
        current_value.append(c);
      }
    }
    if (current_value!=null) {
      result.add(current_value.toString());
    }
    return result;
  }
  
  public String parseValue (ListIterator<String> i_arg, Parameters other_parameters)
  {
    if (valueCount==0) {
      // Valeur booleenne, la présence du paramètre positionne la valeur au contraire du défaut
      boolean default_value = getBooleanValue (defaultValue);
      boolean value = !default_value;
      return value ? "true" : "false";
    }
    else if (valueCount==1) {
      if (i_arg.hasNext()) {
        return i_arg.next();
      }
      else {
        return null;
      }
    }
    else if (valueCount>1) {
      String values = "";
      // Liste de valeurs avec nombre fixe
      for (int i=0; i<valueCount && i_arg.hasNext();i++) {
        if (values.length()>0) {
          values += listSeparator;
        }
        String value = i_arg.next();
        values += quoteListSeparator (value);
      }
      return values;
    }
    else {
      // Liste ouverte de valeurs, on s'arrête quand on trouve un autre paramètre
      String values = "";
      while (i_arg.hasNext()) {
        String next_value = i_arg.next();
        if (other_parameters == null || other_parameters.findOption(next_value)==null) {
          // Ce n'est pas un autre paramètre, on le met dans la liste
          if (values.length()>0) {
            values += listSeparator;
          }
          values += quoteListSeparator (next_value);
        }
        else {
          // C'est un paramètre => sera traité comme tel
          i_arg.previous();
          break;
        }
      }
      return values;
    }
  }
  
  // Récupère une valeur booleenne
  public static boolean getBooleanValue (Object value)
  {
    if (String.class.isInstance(value)) {
      return getBooleanValue ((String) value);
    }
    else if (Boolean.class.isInstance(value)) {
      return (Boolean) value;
    }
    else return getBooleanValue (value.toString());
  }
  
  public static boolean getBooleanValue (String s)
  {
    if (s==null) {
      return false;
    }
    else {
      s = s.toLowerCase();
      if ("1".equals(s) || "true".equals(s)) {
        return true;
      }
      else return false;
    }
  }
  
  public static int getIntegerValue (Object value)
  {
    if (String.class.isInstance(value)) {
      return getIntegerValue ((String) value);
    }
    else if (Integer.class.isInstance(value)) {
      return (Integer) value;
    }
    else return getIntegerValue (value.toString());
  }
  
  public static int getIntegerValue (String s)
  {
    if (s==null) {
      return 0;
    }
    else {
      return Integer.parseInt(s);
    }
  }
  
  @SuppressWarnings("unchecked")
  public static List<String> getListValue (Object value)
  {
    if (String.class.isInstance(value)) {
      return getListValue ((String) value);
    }
    else if (List.class.isInstance(value)) {
      return (List<String>) value;
    }
    else return getListValue (value.toString());
  }
  
  public static List<String> getListValue (String s, String sep_regex)
  {
    String [] values = s.split(sep_regex);
    return Arrays.asList(values);
  }
  
  public String toString() {
    return "Parameter["+propertyName+"]";
  }
  
  private void testArgs (String [] args)
  {
    System.out.print ("args =");
    for (int i=0; i<args.length; i++) {
      System.out.print (" " + args[i]);
    }
    System.out.println("");
    String s1 = parseValue(Arrays.asList(args).listIterator(), null);
    System.out.println("s="+s1);
    List<String> l1 = unquoteList(s1);
    System.out.println("l="+l1);
  }
  
  public static void main(String [] args)
  {
    Parameter p1 = new Parameter ("test", false, "", "Test Liste", true, -1, "", null);
    p1.testArgs(new String [] { "essai", "un,deux", "1,2,3", "", "fin", "back\\quote", "back\\quote,comma" });
    p1.testArgs(new String [] { "essai", "un,deux", "1,2,3", "", "fin", "" });

  }
}
