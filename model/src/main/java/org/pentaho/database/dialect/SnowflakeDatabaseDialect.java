/*! ******************************************************************************
 *
 * Pentaho
 *
 * Copyright (C) 2024 - 2026 by Pentaho Canada Inc. : http://www.pentaho.com
 *
 * Use of this software is governed by the Business Source License included
 * in the LICENSE.TXT file.
 *
 * Change Date: 2030-06-15
 ******************************************************************************/


package org.pentaho.database.dialect;

import org.pentaho.database.DatabaseDialectException;
import org.pentaho.database.IValueMeta;
import org.pentaho.database.model.DatabaseAccessType;
import org.pentaho.database.model.DatabaseConnection;
import org.pentaho.database.model.DatabaseType;
import org.pentaho.database.model.IDatabaseConnection;
import org.pentaho.database.model.IDatabaseType;

public class SnowflakeDatabaseDialect extends AbstractDatabaseDialect {

  public static final String WAREHOUSE = "warehouse";

  public static final String DRIVER_CLASS = "net.snowflake.client.api.driver.SnowflakeDriver";
  public static final String REMOVED_DRIVER_CLASS = "com.snowflake.client.jdbc.SnowflakeDriver";
  public static final String DEPRECATED_DRIVER_CLASS = "net.snowflake.client.jdbc.SnowflakeDriver";

  public static boolean isLegacyDriverClass( String driverClass ) {
    if ( driverClass == null ) {
      return false;
    }
    String trimmed = driverClass.trim();
    return REMOVED_DRIVER_CLASS.equals( trimmed ) || DEPRECATED_DRIVER_CLASS.equals( trimmed );
  }

  public static final IDatabaseType DBTYPE = new DatabaseType( "Snowflake", "SNOWFLAKEHV", DatabaseAccessType.getList(
    DatabaseAccessType.NATIVE, DatabaseAccessType.JNDI ), 443,
    "https://docs.snowflake.net/manuals/user-guide/jdbc-configure.html#jdbc-driver-connection-string" );

  @Override public String getURL( IDatabaseConnection connection ) throws DatabaseDialectException {
    String warehouse = connection.getAttributes().get( WAREHOUSE );
    return getNativeJdbcPre() + connection.getHostname() + ":"
      + ( isEmpty( connection.getDatabasePort() ) ? "443" : connection.getDatabasePort() ) + "/?db="
      + ( connection.getDatabaseName() == null ? "" : connection.getDatabaseName() )
      + ( warehouse == null ? "" : "&warehouse=" + warehouse );
  }

  @Override public String getExtraOptionSeparator() {
    return "&";
  }

  @Override public String getExtraOptionIndicator() {
    return "?";
  }

  @Override
  public IDatabaseConnection createNativeConnection( String jdbcUrl ) {
    int queryIndex = jdbcUrl.indexOf( getExtraOptionIndicator() );
    if ( queryIndex < 0 ) {
      return super.createNativeConnection( jdbcUrl.endsWith( "/" ) ? jdbcUrl : jdbcUrl + "/" );
    }
    String authority = jdbcUrl.substring( 0, queryIndex );
    if ( !authority.endsWith( "/" ) ) {
      authority += "/";
    }
    DatabaseConnection connection = (DatabaseConnection) super.createNativeConnection( authority );
    setDatabaseNameAndParams( connection, jdbcUrl.substring( queryIndex ) );
    return connection;
  }

  @Override
  protected void setDatabaseNameAndParams( DatabaseConnection connection, String databaseNameAndParams ) {
    int queryIndex = databaseNameAndParams.indexOf( getExtraOptionIndicator() );
    if ( queryIndex >= 0 ) {
      String query = databaseNameAndParams.substring( queryIndex + 1 );
      for ( String parameter : query.split( getExtraOptionSeparator() ) ) {
        String[] nameAndValue = parameter.split( getExtraOptionValueSeparator(), 2 );
        String name = nameAndValue[0];
        if ( !name.trim().isEmpty() ) {
          String value = nameAndValue.length == 2 ? nameAndValue[1] : "";
          if ( "db".equals( name ) ) {
            connection.setDatabaseName( value );
          } else if ( WAREHOUSE.equals( name ) ) {
            connection.getAttributes().put( WAREHOUSE, value );
          } else {
            connection.addExtraOption( connection.getDatabaseType().getShortName(), name, value );
          }
        }
      }
    }
  }

  @Override
  public String getAddColumnStatement( String tablename, IValueMeta v, String tk, boolean useAutoinc, String pk,
                                       boolean semicolon ) {
    return null;
  }

  @Override
  public String getModifyColumnStatement( String tablename, IValueMeta v, String tk, boolean useAutoinc, String pk,
                                          boolean semicolon ) {
    return null;
  }

  @Override
  public String getFieldDefinition( IValueMeta v, String tk, String pk, boolean useAutoinc, boolean addFieldname,
                                    boolean addCr ) {
    return null;
  }

  @Override public String[] getUsedLibraries() {
    return new String[] { "snowflake-jdbc-4.4.1.jar" };
  }

  @Override public String getNativeDriver() {
    return DRIVER_CLASS;
  }

  @Override public IDatabaseType getDatabaseType() {
    return DBTYPE;
  }

  @Override public String getEndQuote() {
    return "";
  }

  @Override public String getStartQuote() {
    return "";
  }

  @Override public String getNativeJdbcPre() {
    return "jdbc:snowflake://";
  }
}
