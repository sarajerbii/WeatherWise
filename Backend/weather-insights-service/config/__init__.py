"""Pilote MySQL : PyMySQL (pur Python, sans compilation) se substitue à mysqlclient."""
try:
    import pymysql

    # Django exige mysqlclient >= 2.2.1 : on déclare une version compatible pour le pilote de substitution.
    pymysql.version_info = (2, 2, 1, "final", 0)
    pymysql.install_as_MySQLdb()
except ImportError:  # SQLite uniquement (DB_ENGINE=sqlite)
    pass
