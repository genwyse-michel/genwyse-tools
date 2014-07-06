package com.genwyse.tools;

import java.io.File;
import java.net.URL;

import org.apache.log4j.Logger;

public class RessourceProperties extends Properties {
	/**
	 * 
	 */
	private static final long serialVersionUID = 3027971934498757820L;
	private static final Logger logger = Logger.getLogger(Properties.class);
	public RessourceProperties (Class<?> clazz, String prop_path) {
		super (findFile (clazz, prop_path));
	}
	
	private static File findFile (Class<?> clazz, String prop_path) {
		URL location = clazz.getResource(prop_path);
		if (location==null) {
		  location = ClassLoader.getSystemResource(prop_path);
		}
		if (location!=null) {
			return new File (location.getPath());
		}
		else {
			logger.error("Le fichier de propriété n'a pas été trouvé: "+prop_path);
			return null;
		}
	}
}
