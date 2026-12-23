-- Lab 5 reports "blocks read" from the session's own statistics (session logical reads before and after a query).
ALTER SESSION SET CONTAINER = FREEPDB1;
GRANT SELECT ON sys.v_$mystat TO lab;
GRANT SELECT ON sys.v_$statname TO lab;
