package com.genwyse.jdbc;

import java.sql.SQLException;

public abstract class Sequence {
	protected Database db = null;
	protected String name;
  public Sequence (Database seq_db, String seq_name)
  {
  	db = seq_db;
  	name = seq_name;
  }
  
  public abstract long getNextValue (boolean create) throws SQLException;
}
