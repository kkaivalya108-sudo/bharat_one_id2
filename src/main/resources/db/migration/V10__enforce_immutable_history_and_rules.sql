-- Application permissions already deny updates/deletes to these tables. These
-- triggers add a second database-level guard against accidental rewrites by
-- future code or a mistakenly broadened runtime grant.
CREATE FUNCTION reject_immutable_record_change()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'Rows in table % are append-only; % is not allowed',
        TG_TABLE_NAME, TG_OP
        USING ERRCODE = '55000';
END;
$$;

CREATE TRIGGER audit_logs_reject_mutation
    BEFORE UPDATE OR DELETE ON audit_logs
    FOR EACH ROW EXECUTE FUNCTION reject_immutable_record_change();

CREATE TRIGGER eligibility_rulesets_reject_mutation
    BEFORE UPDATE OR DELETE ON eligibility_rulesets
    FOR EACH ROW EXECUTE FUNCTION reject_immutable_record_change();

CREATE TRIGGER eligibility_conditions_reject_mutation
    BEFORE UPDATE OR DELETE ON eligibility_conditions
    FOR EACH ROW EXECUTE FUNCTION reject_immutable_record_change();

COMMENT ON FUNCTION reject_immutable_record_change() IS
    'Rejects updates/deletes on append-only audit history and published eligibility rules.';
