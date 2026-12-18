package opentera.module.pit;

import java.util.UUID;

final class AliasNotice {
    final UUID alias;
    final String evidence;

    AliasNotice(UUID alias, String evidence) {
        this.alias = alias;
        this.evidence = evidence;
    }
}
