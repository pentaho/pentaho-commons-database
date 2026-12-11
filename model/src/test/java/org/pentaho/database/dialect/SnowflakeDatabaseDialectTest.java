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

import org.junit.Test;
import org.pentaho.database.DatabaseDialectException;
import org.pentaho.database.model.DatabaseAccessType;
import org.pentaho.database.model.DatabaseConnection;
import org.pentaho.database.model.IDatabaseConnection;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SnowflakeDatabaseDialectTest {
  @Test
  public void usesSnowflakeJdbc4Driver() {
    SnowflakeDatabaseDialect dialect = new SnowflakeDatabaseDialect();
    assertEquals( SnowflakeDatabaseDialect.DRIVER_CLASS, dialect.getNativeDriver() );
  }

  @Test
  public void detectsLegacyDriverClasses() {
    assertTrue( SnowflakeDatabaseDialect.isLegacyDriverClass( SnowflakeDatabaseDialect.REMOVED_DRIVER_CLASS ) );
    assertTrue( SnowflakeDatabaseDialect.isLegacyDriverClass( SnowflakeDatabaseDialect.DEPRECATED_DRIVER_CLASS ) );
    assertFalse( SnowflakeDatabaseDialect.isLegacyDriverClass( SnowflakeDatabaseDialect.DRIVER_CLASS ) );
    assertFalse( SnowflakeDatabaseDialect.isLegacyDriverClass( null ) );
  }

  @Test
  public void parsesSnowflakeConnectionSettings() throws DatabaseDialectException {
    SnowflakeDatabaseDialect dialect = new SnowflakeDatabaseDialect();
    String url = "jdbc:snowflake://account.snowflakecomputing.com:443/?db=test&warehouse=WH";

    IDatabaseConnection conn = dialect.createNativeConnection( url );

    assertEquals( SnowflakeDatabaseDialect.DBTYPE, conn.getDatabaseType() );
    assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    assertEquals( "account.snowflakecomputing.com", conn.getHostname() );
    assertEquals( "443", conn.getDatabasePort() );
    assertEquals( "test", conn.getDatabaseName() );
    assertEquals( "WH", conn.getAttributes().get( SnowflakeDatabaseDialect.WAREHOUSE ) );
    assertTrue( conn.getExtraOptions().isEmpty() );
    assertEquals( url, dialect.getURLWithExtraOptions( conn ) );
  }

  @Test
  public void parsesPortlessSnowflakeConnectionWithHttpsAuthenticator() throws DatabaseDialectException {
    SnowflakeDatabaseDialect dialect = new SnowflakeDatabaseDialect();
    String query = "?db=test&warehouse=WH&authenticator=https://example.okta.com";
    for ( String separator : new String[] { "/", "" } ) {
      IDatabaseConnection conn = dialect.createNativeConnection(
        "jdbc:snowflake://account.snowflakecomputing.com" + separator + query );

      assertEquals( "account.snowflakecomputing.com", conn.getHostname() );
      assertNull( conn.getDatabasePort() );
      assertEquals( "test", conn.getDatabaseName() );
      assertEquals( "WH", conn.getAttributes().get( SnowflakeDatabaseDialect.WAREHOUSE ) );
      assertEquals( "https://example.okta.com", conn.getExtraOptions().get( "SNOWFLAKEHV.authenticator" ) );
      assertEquals( "jdbc:snowflake://account.snowflakecomputing.com:443/" + query,
        dialect.getURLWithExtraOptions( conn ) );
    }
  }

  @Test
  public void preservesEmptyDatabaseNameWhenSerializingSnowflakeConnection() throws DatabaseDialectException {
    SnowflakeDatabaseDialect dialect = new SnowflakeDatabaseDialect();
    String url = "jdbc:snowflake://account.snowflakecomputing.com:443/?db=&warehouse=WH";

    IDatabaseConnection conn = dialect.createNativeConnection( url );

    assertNull( conn.getDatabaseName() );
    assertEquals( "WH", conn.getAttributes().get( SnowflakeDatabaseDialect.WAREHOUSE ) );
    assertEquals( url, dialect.getURLWithExtraOptions( conn ) );
  }

  @Test
  public void defaultsMissingPortWhenSerializingSnowflakeConnection() throws DatabaseDialectException {
    SnowflakeDatabaseDialect dialect = new SnowflakeDatabaseDialect();
    IDatabaseConnection conn = dialect.createNativeConnection(
      "jdbc:snowflake://account.snowflakecomputing.com/?db=test&warehouse=WH" );
    String expectedUrl = "jdbc:snowflake://account.snowflakecomputing.com:443/?db=test&warehouse=WH";

    assertEquals( expectedUrl, dialect.getURLWithExtraOptions( conn ) );

    conn.setDatabasePort( "" );
    assertEquals( expectedUrl, dialect.getURLWithExtraOptions( conn ) );
  }

  @Test
  public void parsesSnowflakeQueryParametersInAnyOrder() throws DatabaseDialectException {
    SnowflakeDatabaseDialect dialect = new SnowflakeDatabaseDialect();
    IDatabaseConnection conn = dialect.createNativeConnection(
      "jdbc:snowflake://account.snowflakecomputing.com:443/?warehouse=WH&CLIENT_SESSION_KEEP_ALIVE=true&db=test" );

    assertEquals( "test", conn.getDatabaseName() );
    assertEquals( "WH", conn.getAttributes().get( SnowflakeDatabaseDialect.WAREHOUSE ) );
    assertEquals( 1, conn.getExtraOptions().size() );
    assertEquals( "true", conn.getExtraOptions().get( "SNOWFLAKEHV.CLIENT_SESSION_KEEP_ALIVE" ) );
    assertEquals(
      "jdbc:snowflake://account.snowflakecomputing.com:443/?db=test&warehouse=WH&CLIENT_SESSION_KEEP_ALIVE=true",
      dialect.getURLWithExtraOptions( conn ) );
  }

  @Test
  public void preservesEmptyAndEncodedSnowflakeSettings() throws DatabaseDialectException {
    SnowflakeDatabaseDialect dialect = new SnowflakeDatabaseDialect();
    String url = "jdbc:snowflake://account.snowflakecomputing.com:443/?db=test%20NAME&warehouse=&token=a=b";
    IDatabaseConnection conn = dialect.createNativeConnection( url );

    assertEquals( "test%20NAME", conn.getDatabaseName() );
    assertEquals( "", conn.getAttributes().get( SnowflakeDatabaseDialect.WAREHOUSE ) );
    assertEquals( "a=b", conn.getExtraOptions().get( "SNOWFLAKEHV.token" ) );
    assertEquals( url, dialect.getURLWithExtraOptions( conn ) );
  }

  @Test
  public void omitsAbsentWarehouseWhenSerializingSnowflakeConnection() throws DatabaseDialectException {
    SnowflakeDatabaseDialect dialect = new SnowflakeDatabaseDialect();
    String url = "jdbc:snowflake://account.snowflakecomputing.com:443/?db=test";

    IDatabaseConnection conn = dialect.createNativeConnection( url );

    assertFalse( conn.getAttributes().containsKey( SnowflakeDatabaseDialect.WAREHOUSE ) );
    assertEquals( url, dialect.getURLWithExtraOptions( conn ) );
  }

  @Test
  public void databaseOptionsUsesCorrectSeparator() throws DatabaseDialectException {
    SnowflakeDatabaseDialect dialect = new SnowflakeDatabaseDialect();
    IDatabaseConnection conn = new DatabaseConnection();
    conn.setDatabaseType( SnowflakeDatabaseDialect.DBTYPE );
    conn.setHostname( "abc.snowflake.com" );
    conn.setDatabasePort( "123" );
    conn.setDatabaseName( "words" );
    conn.addExtraOption( SnowflakeDatabaseDialect.DBTYPE.getShortName(), "CLIENT_SESSION_KEEP_ALIVE", "true" );
    assertEquals( "jdbc:snowflake://abc.snowflake.com:123/?db=words&CLIENT_SESSION_KEEP_ALIVE=true",
      dialect.getURLWithExtraOptions( conn ) );
  }
}
