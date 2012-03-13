package com.genwyse.jdbc.postgres;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.apache.log4j.Logger;

import com.genwyse.jdbc.Database;

public class Sequence extends com.genwyse.jdbc.Sequence {
	private static Logger logger = Logger.getLogger(Sequence.class);
	
	// Cf. http://developer.postgresql.org/pgdocs/postgres/errcodes-appendix.html
	private final String ERR_UNDEFINED_TABLE = "42P01";

	public Sequence(Database seq_db, String seq_name) {
	  super(seq_db, seq_name);
  }

	@Override
  public long getNextValue(boolean create) throws SQLException {
  	// TODO: gérer les pertes de connexion DB
    String select_sql = "SELECT nextval ('" + name + "')";
    Statement stmt = null;
    
    try {
      stmt = db.getConnection().createStatement();
      try {
      	stmt.execute(select_sql);
      } catch (SQLException e) {
      	String sql_state = e.getSQLState();
      	if (ERR_UNDEFINED_TABLE.equals(sql_state)) {
      		// Création de la séquence si nécessaire et on relance la requete
      		if (create) {
      			String create_sql = "CREATE SEQUENCE " + name;
      			try {
  	          stmt.execute(create_sql);
  	        	stmt.execute(select_sql);
            } catch (SQLException e1) {
            	// Erreur, impossible de créer la séquence, on logge et on abandonne
            	logger.error("SQL="+create_sql);
            	logger.error("SQL="+select_sql);
            	throw e1;
            }
      		}
      	}
      	else {
      		// création pas demandée, on sort en exception
      		logger.error ("La séquence n'existe pas:"+name);
      		throw e;
      	}
      }
      ResultSet result = stmt.getResultSet();
      result.first();
	    long seq_value = result.getLong(1);
	    return seq_value;
    } catch (SQLException e) {
    	logger.error("SQL="+select_sql);
    	throw e;
    } finally {
      if (stmt!= null) {
        try {
          stmt.close();
          stmt = null;
       } catch (SQLException e) {
        	throw e;
        }
      }
    }
  }

}
