package com.genwyse.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.apache.log4j.Logger;

public class Database {
	private static Logger logger = Logger.getLogger(Database.class);
	
  private String driverClass;
  private String dbUrl;
  private Connection connection = null;

  public Database(String driver_class, String jdbc_url) {
    driverClass = driver_class;
    dbUrl = jdbc_url;
  }

  public boolean connect(String user, String pwd) {

    try {
    	logger.info("Connexion DB: driver="+driverClass+" user="+user);
      Class.forName(driverClass);
      connection = DriverManager.getConnection(dbUrl, user, pwd);
    } catch (SQLException e) {
      // TODO Auto-generated catch block
    	logger.error(e);
    } catch (ClassNotFoundException e) {
      // TODO Auto-generated catch block
    	logger.error(e);
    }
    return true;
  }

  static public Database createDefaultDatabase ()
	{
		// Récupère les informations de configuration (TODO)
    //   Driver Oracle par défaut: oracle.jdbc.driver.OracleDriver
    //   Driver Oracle DocusShare : com.xerox.docushare.jdbc.oracle.OracleDriver (verrouillé !?)
		return new Database ("com.xerox.docushare.jdbc.oracle.OracleDriver", "jdbc:docushare:oracle://vm2003ed:1521;SID=EDOC");
	}
  
  public Connection getConnection ()
  {
    return connection;
  }
  
  static public void test () {
     
    Database db = createDefaultDatabase ();
    db.connect ("DOCUSHARE", "yenapas");
  }
  
  static public String quote (String s)
  {

    return "'"+s.replace("'", "''")+"'";
  }
}
