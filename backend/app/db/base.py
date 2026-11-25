from geoalchemy2.types import Geography
import geoalchemy2.admin.dialects.sqlite as sqlite_admin
from sqlalchemy import MetaData
from sqlalchemy.ext.compiler import compiles
from sqlalchemy.orm import DeclarativeBase
from sqlalchemy.sql.functions import GenericFunction

# Prevent GeoAlchemy2 from attempting SpatiaLite function calls or ST_GeogFromText on plain SQLite in unit tests
sqlite_admin.create_spatial_index = lambda bind, table, col: None
Geography.column_expression = lambda self, col: col
Geography.bind_expression = lambda self, bindvalue: bindvalue

POSTGRES_NAMING_CONVENTION = {
    "ix": "ix_%(column_0_label)s",
    "uq": "uq_%(table_name)s_%(column_0_name)s",
    "ck": "ck_%(table_name)s_%(constraint_name)s",
    "fk": "fk_%(table_name)s_%(column_0_name)s_%(referred_table_name)s",
    "pk": "pk_%(table_name)s"
}

@compiles(Geography, "sqlite")
def compile_geography_sqlite(element, compiler, **kw):
    """Compiles Geography column types as VARCHAR for SQLite unit testing."""
    return "VARCHAR"

class Base(DeclarativeBase):
    """Base class for all SQLAlchemy 2.0 ORM models."""
    metadata = MetaData(naming_convention=POSTGRES_NAMING_CONVENTION)
