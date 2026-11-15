

Schema: The only indexes are the two auto-created LOOKUP indexes. There are no constraints, not even on  Directory.id , so  MATCH (d:Directory {id:$parentId})  is a full label scan on every request. The  @Id  fields aren't backed by uniqueness constraints either.

Why the query is slow

1. Variable-length expansion. `CONTAINS*..5000` walks the entire subtree on every request. For a high-level directory that is all media under it. It runs twice, once for Image and once for Video, so the subtree is walked twice.
2. Sort before page. `ORDER BY ... SKIP/LIMIT` runs after the `UNION ALL`. Every media node is materialized with 14 properties and sorted, only to return about 50 rows. Property reads are the expensive part.
3. Anti-join on `EDITS`. `NOT EXISTS { (:Image)-[:EDITS]->(i) }` runs per image. It is cheap with a degree check, but it is wasted work when it is repeated on every request.
4. The count query repeats the same full traversal, so each page request costs roughly two traversals.
5. No usable sort index. The sort keys (`captureInstant`, `lastModified`, `path`) are split across two labels, so no index can serve the ordering.

Options, from lowest to highest impact

1. Add constraints and indexes: a uniqueness constraint on `Directory.id`, `Image.id` and `Video.id`, plus an index on `Image.path`/`Video.path`. This is cheap and fixes the anchor lookup, but it won't fix the traversal.
2. Cut the traversal cost.
• Replace `*..5000` with `*0..`, since real depth is small. This is minor.
• Do the sort and limit on a slim projection (id, `captureInstant`, `lastModified`, `path`) first, then fetch the full properties for the page only.
• Fold the count and page queries into a single traversal, or cache the count.
3. Denormalize ancestry. This is the real fix. Store ancestor info on each media node, either:
• (a) an `ancestorIds` list property with a range or list index. This is awkward in Neo4j because list membership isn't index-friendly for ordering.
• (b) a materialized `(:Directory)-[:HAS_MEDIA]->(media)` edge from every ancestor. Writes get heavier, but the read is a one-hop expand and there's no recursion.
• (c) a materialized path prefix: since `Directory.path` already encodes the hierarchy, use `WHERE i.dirPath STARTS WITH $dirPath` on a RANGE index. It is simple and supports STARTS WITH, but it is brittle if a path contains `/` edge cases or gets renamed.
4. Unify the label. Add a shared `:Media` label on Image and Video, with a composite RANGE index on `(captureInstant, lastModified, path)`. This removes the `UNION` and the double traversal. Ordering is served by the index only if the filter is also index-supported, which is why option 3 pairs well with it.
5. Replace the `EDITS` anti-join with a flag. Maintain `hasOriginal` or `isEditedVersion` as a boolean property, set in `EditedVersionsLinker`. The filter then becomes a plain predicate, and it can go in the index.

My recommendation

Do 1, then 3(b) or 3(c) combined with 4 and 5. In practice that means a `:Media` label, a boolean `hidden`/`isOriginalOfEdit` flag, and one of:

• Ancestor edges (`HAS_MEDIA`): the most robust choice, and it is maintained by the scanner listeners.
• A `dirPath` prefix: the smaller change. Moving a directory means rewriting its descendants' `dirPath`.

Neither of these is a pure Neo4j "tuning" fix. Both need scanner changes, a backfill migration, and updates to the integration tests.


---

1. Avoid two recursive traversals. The page query and count query each walk the full subtree. Change the query shape so Image and Video are found in one traversal, then filtered by label.
2. Remove or precompute the `EDITS` anti-join. Store a boolean such as `isEditedOriginal` on media when linking versions, then filter on that property instead of running an existence subquery for every media node.
3. Avoid scanning and sorting all media for every page. Materialize descendant-media membership, e.g. `(:Directory)-[:HAS_MEDIA]->(:Media)`, and query a one-hop relationship. Pair it with a shared `:Media` label and an index supporting the default sort.
4. Reduce count cost. Cache or maintain an exact media count per directory/subtree. The endpoint would then not run a second recursive count query.
