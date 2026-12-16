/*! ******************************************************************************
 *
 * Pentaho
 *
 * Copyright (C) 2024 by Hitachi Vantara, LLC : http://www.pentaho.com
 *
 * Use of this software is governed by the Business Source License included
 * in the LICENSE.TXT file.
 *
 * Change Date: 2028-08-13
 ******************************************************************************/


package org.pentaho.database.service;

import org.junit.Assert;
import org.junit.Test;
import org.pentaho.database.DatabaseDialectException;
import org.pentaho.database.dialect.GenericDatabaseDialect;
import org.pentaho.database.dialect.MSSQLServerNativeDatabaseDialect;
import org.pentaho.database.dialect.SnowflakeDatabaseDialect;
import org.pentaho.database.model.DatabaseAccessType;
import org.pentaho.database.model.IDatabaseConnection;
import org.pentaho.database.util.DatabaseTypeHelper;
import org.pentaho.di.core.KettleEnvironment;
import org.pentaho.di.core.database.DatabaseMeta;

@SuppressWarnings( "nls" )
public class DatabaseConnectionServiceIT {

  @Test
  public void testMSSQL() throws Exception {
    KettleEnvironment.init( false );
    DatabaseMeta dbmeta = new DatabaseMeta();
    dbmeta.setDatabaseType( "MSSQL" );
    dbmeta.setHostname( "localhost" );
    dbmeta.setDBName( "test" );
    System.out.println( dbmeta.getURL() );
    dbmeta.setServername( "test" ); //(true);
  }

  @Test
  public void testCreateSnowflakeConnectionFromDriverClasses() throws DatabaseDialectException {
    DatabaseDialectService dialectService = new DatabaseDialectService( false );
    DatabaseConnectionService connectionService = new DatabaseConnectionService( dialectService );
    String url = "jdbc:snowflake://account.snowflakecomputing.com:443/?db=test&warehouse=WH";
    for ( String driver : new String[] { SnowflakeDatabaseDialect.REMOVED_DRIVER_CLASS,
      SnowflakeDatabaseDialect.DEPRECATED_DRIVER_CLASS, SnowflakeDatabaseDialect.DRIVER_CLASS } ) {
      IDatabaseConnection conn = connectionService.createDatabaseConnection( driver, url );

      Assert.assertEquals( SnowflakeDatabaseDialect.DBTYPE.getShortName(), conn.getDatabaseType().getShortName() );
      Assert.assertEquals( "account.snowflakecomputing.com", conn.getHostname() );
      Assert.assertEquals( "443", conn.getDatabasePort() );
      Assert.assertEquals( "test", conn.getDatabaseName() );
      Assert.assertEquals( "WH", conn.getAttributes().get( SnowflakeDatabaseDialect.WAREHOUSE ) );
      Assert.assertEquals( url, dialectService.getDialect( conn ).getURLWithExtraOptions( conn ) );
    }
  }

  @Test
  public void testCreateSnowflakeConnectionFromLegacyDriversWithoutPort() throws DatabaseDialectException {
    DatabaseDialectService dialectService = new DatabaseDialectService( false );
    DatabaseConnectionService connectionService = new DatabaseConnectionService( dialectService );
    String url = "jdbc:snowflake://account.snowflakecomputing.com/?db=test&warehouse=WH";
    String expectedUrl = "jdbc:snowflake://account.snowflakecomputing.com:443/?db=test&warehouse=WH";
    for ( String driver : new String[] { SnowflakeDatabaseDialect.REMOVED_DRIVER_CLASS,
      SnowflakeDatabaseDialect.DEPRECATED_DRIVER_CLASS } ) {
      IDatabaseConnection conn = connectionService.createDatabaseConnection( driver, url );

      Assert.assertEquals( SnowflakeDatabaseDialect.DBTYPE.getShortName(), conn.getDatabaseType().getShortName() );
      Assert.assertEquals( "account.snowflakecomputing.com", conn.getHostname() );
      Assert.assertEquals( "test", conn.getDatabaseName() );
      Assert.assertEquals( "WH", conn.getAttributes().get( SnowflakeDatabaseDialect.WAREHOUSE ) );
      Assert.assertEquals( expectedUrl, dialectService.getDialect( conn ).getURLWithExtraOptions( conn ) );
    }
  }

  @Test
  public void testCreateSnowflakeConnectionFromLegacyDriversWithHttpsAuthenticator() throws DatabaseDialectException {
    DatabaseDialectService dialectService = new DatabaseDialectService( false );
    DatabaseConnectionService connectionService = new DatabaseConnectionService( dialectService );
    String query = "?db=test&warehouse=WH&authenticator=https://example.okta.com";
    String url = "jdbc:snowflake://account.snowflakecomputing.com/" + query;
    for ( String driver : new String[] { SnowflakeDatabaseDialect.REMOVED_DRIVER_CLASS,
      SnowflakeDatabaseDialect.DEPRECATED_DRIVER_CLASS } ) {
      IDatabaseConnection conn = connectionService.createDatabaseConnection( driver, url );

      Assert.assertEquals( SnowflakeDatabaseDialect.DBTYPE.getShortName(), conn.getDatabaseType().getShortName() );
      Assert.assertEquals( "account.snowflakecomputing.com", conn.getHostname() );
      Assert.assertEquals( "test", conn.getDatabaseName() );
      Assert.assertEquals( "WH", conn.getAttributes().get( SnowflakeDatabaseDialect.WAREHOUSE ) );
      Assert.assertEquals( "https://example.okta.com", conn.getExtraOptions().get( "SNOWFLAKEHV.authenticator" ) );
      Assert.assertEquals( "jdbc:snowflake://account.snowflakecomputing.com:443/" + query,
        dialectService.getDialect( conn ).getURLWithExtraOptions( conn ) );
    }
  }

  @Test
  public void testCreateSnowflakeConnectionFromLegacyDriversWithoutWarehouse() throws DatabaseDialectException {
    DatabaseDialectService dialectService = new DatabaseDialectService( false );
    DatabaseConnectionService connectionService = new DatabaseConnectionService( dialectService );
    String url = "jdbc:snowflake://account.snowflakecomputing.com:443/?db=test";
    for ( String driver : new String[] { SnowflakeDatabaseDialect.REMOVED_DRIVER_CLASS,
      SnowflakeDatabaseDialect.DEPRECATED_DRIVER_CLASS } ) {
      IDatabaseConnection conn = connectionService.createDatabaseConnection( driver, url );

      Assert.assertEquals( SnowflakeDatabaseDialect.DBTYPE.getShortName(), conn.getDatabaseType().getShortName() );
      Assert.assertEquals( "account.snowflakecomputing.com", conn.getHostname() );
      Assert.assertEquals( "test", conn.getDatabaseName() );
      Assert.assertNull( conn.getAttributes().get( SnowflakeDatabaseDialect.WAREHOUSE ) );
      Assert.assertEquals( url, dialectService.getDialect( conn ).getURLWithExtraOptions( conn ) );
    }
  }

  @Test
  public void testLegacySnowflakeDriverWithNonSnowflakeUrlUsesNewDriverClass() {
    DatabaseDialectService dialectService = new DatabaseDialectService( false );
    DatabaseConnectionService connectionService = new DatabaseConnectionService( dialectService );
    IDatabaseConnection conn = connectionService.createDatabaseConnection(
      SnowflakeDatabaseDialect.REMOVED_DRIVER_CLASS, "jdbc:custom://host/db" );

    Assert.assertEquals( "GENERIC", conn.getDatabaseType().getShortName() );
    Assert.assertEquals( SnowflakeDatabaseDialect.DRIVER_CLASS,
      conn.getAttributes().get( GenericDatabaseDialect.ATTRIBUTE_CUSTOM_DRIVER_CLASS ) );
  }

  @Test
  public void testCreateGenericConnection() throws Exception {
    DatabaseDialectService dialectService = new DatabaseDialectService();
    DatabaseConnectionService connectionService = new DatabaseConnectionService();
    DatabaseTypeHelper helper = new DatabaseTypeHelper( dialectService.getDatabaseTypes() );

    IDatabaseConnection conn = connectionService.createDatabaseConnection(
        "org.mysql.Driver", "jdbc:mysql://localhost:1234/testdb" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByShortName( "GENERIC" ), conn.getDatabaseType() );
    Assert.assertEquals( "org.mysql.Driver",
        conn.getAttributes().get( GenericDatabaseDialect.ATTRIBUTE_CUSTOM_DRIVER_CLASS ) );
    Assert.assertEquals( "jdbc:mysql://localhost:1234/testdb",
        conn.getAttributes().get( GenericDatabaseDialect.ATTRIBUTE_CUSTOM_URL ) );

    conn.addExtraOption( conn.getDatabaseType().getShortName(), "test", "true" );

    String urlString = dialectService.getDialect( conn ).getURLWithExtraOptions( conn );
    Assert.assertEquals( "jdbc:mysql://localhost:1234/testdb", urlString );
  }

  @Test
  public void testCreateMySQLDatabaseConnection() throws Exception {
    DatabaseDialectService dialectService = new DatabaseDialectService();
    DatabaseConnectionService connectionService = new DatabaseConnectionService();
    DatabaseTypeHelper helper = new DatabaseTypeHelper( dialectService.getDatabaseTypes() );

    IDatabaseConnection conn = connectionService.createDatabaseConnection(
        "com.mysql.jdbc.Driver", "jdbc:mysql://localhost:1234/testdb" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "MySQL" ), conn.getDatabaseType() );
    Assert.assertEquals( "localhost", conn.getHostname() );
    Assert.assertEquals( "1234", conn.getDatabasePort() );
    Assert.assertEquals( "testdb", conn.getDatabaseName() );

    conn = connectionService.createDatabaseConnection(
        "com.mysql.jdbc.Driver", "jdbc:mysql://localhost/testdb" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "MySQL" ), conn.getDatabaseType() );
    Assert.assertEquals( "localhost", conn.getHostname() );
    Assert.assertEquals( null, conn.getDatabasePort() );
    Assert.assertEquals( "testdb", conn.getDatabaseName() );

    conn = connectionService.createDatabaseConnection(
        "org.gjt.mm.mysql.Driver", "jdbc:mysql://testdb" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "MySQL" ), conn.getDatabaseType() );
    Assert.assertEquals( null, conn.getHostname() );
    Assert.assertEquals( null, conn.getDatabasePort() );
    Assert.assertEquals( "testdb", conn.getDatabaseName() );

    conn = connectionService.createDatabaseConnection(
        "org.gjt.mm.mysql.Driver", "jasddbc:mysql://testdb" );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "Generic database" ), conn.getDatabaseType() );
    Assert.assertEquals( null, conn.getHostname() );
    Assert.assertEquals( null, conn.getDatabasePort() );
    Assert.assertEquals( null, conn.getDatabaseName() );
    Assert.assertEquals( null, conn.getDatabaseName() );
    Assert.assertEquals( "jasddbc:mysql://testdb",
        conn.getAttributes().get( GenericDatabaseDialect.ATTRIBUTE_CUSTOM_URL ) );
    Assert.assertEquals( "org.gjt.mm.mysql.Driver",
        conn.getAttributes().get( GenericDatabaseDialect.ATTRIBUTE_CUSTOM_DRIVER_CLASS ) );

    conn = connectionService.createDatabaseConnection(
        "org.gjt.mm.mysql.Driver", "jdbc:mysql://localhost:1234/testdb?autoCommit=true&test=FALSE" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "MySQL" ), conn.getDatabaseType() );
    Assert.assertEquals( "localhost", conn.getHostname() );
    Assert.assertEquals( "1234", conn.getDatabasePort() );
    Assert.assertEquals( "testdb", conn.getDatabaseName() );
    Assert.assertEquals( 2, conn.getExtraOptions().size() );
    Assert.assertEquals( "true", conn.getExtraOptions().get( "MYSQL.autoCommit" ) );
    Assert.assertEquals( "FALSE", conn.getExtraOptions().get( "MYSQL.test" ) );

    String urlString = dialectService.getDialect( conn ).getURLWithExtraOptions( conn );
    Assert.assertEquals( "jdbc:mysql://localhost:1234/testdb?test=FALSE&autoCommit=true", urlString );

  }

  @Test
  public void testCreateMSSQLNativeDatabaseConnection() throws Exception {
    DatabaseDialectService dialectService = new DatabaseDialectService( false );
    DatabaseConnectionService connectionService = new DatabaseConnectionService( dialectService );
    DatabaseTypeHelper helper = new DatabaseTypeHelper( dialectService.getDatabaseTypes() );

    IDatabaseConnection conn = connectionService.createDatabaseConnection(
        "com.microsoft.sqlserver.jdbc.SQLServerDriver",
        "jdbc:sqlserver://localhost:1234;databaseName=testdb;integratedSecurity=false" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "MS SQL Server (Native)" ), conn.getDatabaseType() );
    Assert.assertEquals( "localhost", conn.getHostname() );
    Assert.assertEquals( "1234", conn.getDatabasePort() );
    Assert.assertEquals( "testdb", conn.getDatabaseName() );
    Assert.assertEquals( "false",
        conn.getAttributes().get( MSSQLServerNativeDatabaseDialect.ATTRIBUTE_USE_INTEGRATED_SECURITY ) );

    conn = connectionService.createDatabaseConnection(
        "com.microsoft.sqlserver.jdbc.SQLServerDriver", "jdbc:sqlserver://localhost;databaseName=testdb" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "MS SQL Server (Native)" ), conn.getDatabaseType() );
    Assert.assertEquals( "localhost", conn.getHostname() );
    Assert.assertEquals( null, conn.getDatabasePort() );
    Assert.assertEquals( "testdb", conn.getDatabaseName() );

    conn = connectionService.createDatabaseConnection(
        "com.microsoft.sqlserver.jdbc.SQLServerDriver", "jdbc:sqlserver://testdb" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "MS SQL Server (Native)" ), conn.getDatabaseType() );
    Assert.assertEquals( "testdb", conn.getHostname() );
    Assert.assertEquals( null, conn.getDatabasePort() );
    Assert.assertEquals( null, conn.getDatabaseName() );

    conn = connectionService.createDatabaseConnection(
        "com.microsoft.sqlserver.jdbc.SQLServerDriver", "jasddbc:mysql://testdb" );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "Generic database" ), conn.getDatabaseType() );
    Assert.assertEquals( null, conn.getHostname() );
    Assert.assertEquals( null, conn.getDatabasePort() );
    Assert.assertEquals( null, conn.getDatabaseName() );
    Assert.assertEquals( null, conn.getDatabaseName() );
    Assert.assertEquals( "jasddbc:mysql://testdb",
        conn.getAttributes().get( GenericDatabaseDialect.ATTRIBUTE_CUSTOM_URL ) );
    Assert.assertEquals( "com.microsoft.sqlserver.jdbc.SQLServerDriver",
        conn.getAttributes().get( GenericDatabaseDialect.ATTRIBUTE_CUSTOM_DRIVER_CLASS ) );

    conn = connectionService.createDatabaseConnection(
        "com.microsoft.sqlserver.jdbc.SQLServerDriver",
        "jdbc:sqlserver://localhost:1234;databaseName=testdb;autoCommit=true;test=FALSE" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "MS SQL Server (Native)" ), conn.getDatabaseType() );
    Assert.assertEquals( "localhost", conn.getHostname() );
    Assert.assertEquals( "1234", conn.getDatabasePort() );
    Assert.assertEquals( "testdb", conn.getDatabaseName() );
    Assert.assertEquals( 2, conn.getExtraOptions().size() );
    Assert.assertEquals( "true", conn.getExtraOptions().get( "MSSQLNative.autoCommit" ) );
    Assert.assertEquals( "FALSE", conn.getExtraOptions().get( "MSSQLNative.test" ) );

    String urlString = dialectService.getDialect( conn ).getURLWithExtraOptions( conn );
    Assert.assertEquals(
        "jdbc:sqlserver://localhost:1234;databaseName=testdb;integratedSecurity=false;test=FALSE;autoCommit=true",
        urlString );

  }

  @Test
  public void testCreateHypersonicDatabaseConnection() throws Exception {
    DatabaseDialectService dialectService = new DatabaseDialectService();
    DatabaseConnectionService connectionService = new DatabaseConnectionService();
    DatabaseTypeHelper helper = new DatabaseTypeHelper( dialectService.getDatabaseTypes() );

    IDatabaseConnection conn = connectionService.createDatabaseConnection(
        "org.hsqldb.jdbcDriver", "jdbc:hsqldb:hsql://localhost:1234/testdb" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "Hypersonic" ), conn.getDatabaseType() );
    Assert.assertEquals( "localhost", conn.getHostname() );
    Assert.assertEquals( "1234", conn.getDatabasePort() );
    Assert.assertEquals( "testdb", conn.getDatabaseName() );

    conn = connectionService.createDatabaseConnection(
        "org.hsqldb.jdbcDriver", "jdbc:hsqldb:hsql://localhost/testdb" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "Hypersonic" ), conn.getDatabaseType() );
    Assert.assertEquals( "localhost", conn.getHostname() );
    Assert.assertEquals( null, conn.getDatabasePort() );
    Assert.assertEquals( "testdb", conn.getDatabaseName() );

    conn = connectionService.createDatabaseConnection(
        "org.hsqldb.jdbcDriver", "jdbc:hsqldb:hsql://testdb" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "Hypersonic" ), conn.getDatabaseType() );
    Assert.assertEquals( null, conn.getHostname() );
    Assert.assertEquals( null, conn.getDatabasePort() );
    Assert.assertEquals( "testdb", conn.getDatabaseName() );

    conn = connectionService.createDatabaseConnection(
        "org.hsqldb.jdbcDriver", "jdbc:hsqldb:file:testdb" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "Hypersonic" ), conn.getDatabaseType() );
    Assert.assertEquals( null, conn.getHostname() );
    Assert.assertEquals( null, conn.getDatabasePort() );
    Assert.assertEquals( "file:testdb", conn.getDatabaseName() );

    conn = connectionService.createDatabaseConnection(
        "org.hsqldb.jdbcDriver", "jdbc:hsqasdldb:testdb" );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "Generic database" ), conn.getDatabaseType() );
    Assert.assertEquals( null, conn.getHostname() );
    Assert.assertEquals( null, conn.getDatabasePort() );
    Assert.assertEquals( null, conn.getDatabaseName() );
    Assert.assertEquals( null, conn.getDatabaseName() );
    Assert.assertEquals( "jdbc:hsqasdldb:testdb",
        conn.getAttributes().get( GenericDatabaseDialect.ATTRIBUTE_CUSTOM_URL ) );
    Assert.assertEquals( "org.hsqldb.jdbcDriver",
        conn.getAttributes().get( GenericDatabaseDialect.ATTRIBUTE_CUSTOM_DRIVER_CLASS ) );

    // test URL parameters
    conn = connectionService.createDatabaseConnection(
        "org.hsqldb.jdbcDriver", "jdbc:hsqldb:hsql://testdb;ifexists=true;test=false" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "Hypersonic" ), conn.getDatabaseType() );
    Assert.assertEquals( null, conn.getHostname() );
    Assert.assertEquals( null, conn.getDatabasePort() );
    Assert.assertEquals( "testdb", conn.getDatabaseName() );
    Assert.assertEquals( 2, conn.getExtraOptions().size() );
    Assert.assertEquals( "true", conn.getExtraOptions().get( "HYPERSONIC.ifexists" ) );
    Assert.assertEquals( "false", conn.getExtraOptions().get( "HYPERSONIC.test" ) );

    conn = connectionService.createDatabaseConnection(
        "org.hsqldb.jdbcDriver", "jdbc:hsqldb:hsql://testdb;ifexists=true;test=false;" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "Hypersonic" ), conn.getDatabaseType() );
    Assert.assertEquals( null, conn.getHostname() );
    Assert.assertEquals( null, conn.getDatabasePort() );
    Assert.assertEquals( "testdb", conn.getDatabaseName() );
    Assert.assertEquals( 2, conn.getExtraOptions().size() );
    Assert.assertEquals( "true", conn.getExtraOptions().get( "HYPERSONIC.ifexists" ) );
    Assert.assertEquals( "false", conn.getExtraOptions().get( "HYPERSONIC.test" ) );

    String urlString = dialectService.getDialect( conn ).getURLWithExtraOptions( conn );
    Assert.assertEquals( "jdbc:hsqldb:testdb;ifexists=true;test=false", urlString );

    conn = connectionService.createDatabaseConnection(
        "org.hsqldb.jdbcDriver", "jdbc:hsqldb:hsql://testdb;" );

    Assert.assertNotNull( conn );
    Assert.assertEquals( DatabaseAccessType.NATIVE, conn.getAccessType() );
    Assert.assertEquals( helper.getDatabaseTypeByName( "Hypersonic" ), conn.getDatabaseType() );
    Assert.assertEquals( null, conn.getHostname() );
    Assert.assertEquals( null, conn.getDatabasePort() );
    Assert.assertEquals( "testdb", conn.getDatabaseName() );
    Assert.assertEquals( 0, conn.getExtraOptions().size() );

  }

}
