#!/bin/bash
# gen_graph.sh — Scans the BicBiomeCraft source tree and generates dependency_data.js
# for the interactive dependency graph viewer.
#
# Usage: ./docs/gen_graph.sh
# Run from the project root or any location (uses absolute paths internally).

set -euo pipefail

PROJECT_ROOT="/run/media/eas/DATA/Games/NXT/BicBiomeCraft"
SRC_ROOT="$PROJECT_ROOT/src"
JAVA_ROOT="$SRC_ROOT/main/java/com/bicbiomecraft"
ASSETS_ROOT="$SRC_ROOT/main/resources/assets/bicbiomecraft"
OUTPUT="$PROJECT_ROOT/docs/dependency_data.js"
HTML="$PROJECT_ROOT/docs/dependency_graph.html"

# Temp files
TMPDIR=$(mktemp -d)
trap 'rm -rf "$TMPDIR"' EXIT

NODES_FILE="$TMPDIR/nodes.txt"
EDGES_FILE="$TMPDIR/edges.txt"
BROKEN_FILE="$TMPDIR/broken.txt"

node_id=0

# Associative arrays for tracking
declare -A NODE_IDS        # key -> id
declare -A REGISTRY_KEYS   # registry key -> 1

# --- Helper: add_node key label type system path ---
add_node() {
    local key="$1" label="$2" type="$3" system="$4" path="$5"
    if [[ -z "${NODE_IDS[$key]:-}" ]]; then
        NODE_IDS["$key"]=$node_id
        # Escape quotes in label
        label="${label//\"/\\\"}"
        echo "{ id: $node_id, key: \"$key\", label: \"$label\", type: \"$type\", system: \"$system\", path: \"$path\" }" >> "$NODES_FILE"
        node_id=$((node_id + 1))
    fi
}

# --- Helper: add_edge source_key target_key type ---
add_edge() {
    local src_key="$1" tgt_key="$2" etype="$3"
    local src_id="${NODE_IDS[$src_key]:-}"
    local tgt_id="${NODE_IDS[$tgt_key]:-}"
    if [[ -n "$src_id" && -n "$tgt_id" && "$src_id" != "$tgt_id" ]]; then
        echo "{ source: $src_id, target: $tgt_id, type: \"$etype\" }" >> "$EDGES_FILE"
    fi
}

# --- Helper: classify_system based on filename/path ---
classify_system() {
    local name="$1"
    case "$name" in
        *[Tt]ree*|*[Ll]og*|*[Ll]eaf*|*[Ss]apling*) echo "Trees" ;;
        *[Zz]one*) echo "Zones" ;;
        *[Cc]loud*) echo "Clouds" ;;
        *[Ee]ntity*|*[Mm]ob*|*[Nn]inja*|*[Ww]onderer*|*[Tt]urret*|*[Ss]oul*|*[Bb]oss*) echo "Entities" ;;
        *[Mm]aterial*|*[Oo]re*|*[Ii]ngot*|*[Aa]rmor*|*[Tt]ier*) echo "Materials" ;;
        *[Bb]iome*) echo "Biomes" ;;
        *[Ii]tem*|*[Ss]taff*|*[Pp]rojectile*|*[Ss]word*|*[Aa]xe*|*[Pp]ickaxe*|*[Ss]pade*|*[Hh]oe*) echo "Items" ;;
        *[Bb]lock*|*[Mm]oss*|*[Pp]lant*) echo "Blocks" ;;
        *[Cc]olor*|*[Cc]hroma*|*[Tt]int*) echo "Blocks" ;;
        *) echo "Blocks" ;;
    esac
}

echo "=== Scanning Java source files ==="

# --- Phase 1: Create nodes for all Java classes ---
while IFS= read -r javafile; do
    relpath="${javafile#$JAVA_ROOT/}"
    classname=$(basename "$javafile" .java)
    key="c:$classname"
    system=$(classify_system "$classname")
    add_node "$key" "$classname" "code" "$system" "$relpath"
done < <(find "$JAVA_ROOT" -name "*.java" -type f | sort)

echo "  Found $node_id Java classes"

# --- Phase 2: Parse imports -> edges between classes ---
echo "=== Parsing imports ==="
import_edges=0
while IFS= read -r javafile; do
    classname=$(basename "$javafile" .java)
    src_key="c:$classname"

    # Internal imports only (com.bicbiomecraft.*)
    while IFS= read -r line; do
        # Extract class name from import
        imported=$(echo "$line" | sed -n 's/^import com\.bicbiomecraft\.[^.]*\.\([A-Za-z_]*\);$/\1/p')
        if [[ -n "$imported" ]]; then
            tgt_key="c:$imported"
            if [[ -n "${NODE_IDS[$tgt_key]:-}" ]]; then
                add_edge "$src_key" "$tgt_key" "imports"
                import_edges=$((import_edges + 1))
            fi
        fi
    done < <(grep -n "^import com\.bicbiomecraft\." "$javafile" 2>/dev/null || true)
done < <(find "$JAVA_ROOT" -name "*.java" -type f)

echo "  Found $import_edges import edges"

# --- Phase 3: extends/implements -> inheritance edges ---
echo "=== Parsing inheritance ==="
inherit_edges=0
while IFS= read -r javafile; do
    classname=$(basename "$javafile" .java)
    src_key="c:$classname"

    # Look for extends/implements with our known class names
    while IFS= read -r parent; do
        tgt_key="c:$parent"
        if [[ -n "${NODE_IDS[$tgt_key]:-}" ]]; then
            add_edge "$src_key" "$tgt_key" "extends"
            inherit_edges=$((inherit_edges + 1))
        fi
    done < <(grep -oP '(?:extends|implements)\s+\K[A-Z][A-Za-z_]+' "$javafile" 2>/dev/null | sort -u || true)
done < <(find "$JAVA_ROOT" -name "*.java" -type f)

echo "  Found $inherit_edges inheritance edges"

# --- Phase 4: new ClassName(...) -> creates edges ---
echo "=== Parsing instantiation ==="
creates_edges=0
while IFS= read -r javafile; do
    classname=$(basename "$javafile" .java)
    src_key="c:$classname"

    while IFS= read -r target; do
        if [[ "$target" != "$classname" ]]; then
            tgt_key="c:$target"
            if [[ -n "${NODE_IDS[$tgt_key]:-}" ]]; then
                add_edge "$src_key" "$tgt_key" "creates"
                creates_edges=$((creates_edges + 1))
            fi
        fi
    done < <(grep -oP 'new\s+\K[A-Z][A-Za-z_]+(?=\s*\()' "$javafile" 2>/dev/null | sort -u || true)
done < <(find "$JAVA_ROOT" -name "*.java" -type f)

echo "  Found $creates_edges creates edges"

# --- Phase 5: REGISTRY.put("key", ...) -> registry nodes + edges ---
echo "=== Parsing REGISTRY.put calls ==="
reg_count=0
while IFS= read -r line; do
    file=$(echo "$line" | cut -d: -f1)
    classname=$(basename "$file" .java)
    src_key="c:$classname"

    # Extract the registry key string
    regkey=$(echo "$line" | grep -oP 'REGISTRY\.put\(\s*"?\K[^",)]+' | head -1)
    if [[ -n "$regkey" ]]; then
        # Normalize: strip "bicbiome:" prefix for the label but keep for key
        label="${regkey#bicbiome:}"
        rkey="r:$label"
        system=$(classify_system "$label")
        add_node "$rkey" "$label" "registry" "$system" ""
        add_edge "$src_key" "$rkey" "registers"
        REGISTRY_KEYS["$label"]=1
        reg_count=$((reg_count + 1))
    fi
done < <(grep -rn 'REGISTRY\.put(' "$JAVA_ROOT" 2>/dev/null || true)

echo "  Found $reg_count registry entries"

# --- Phase 5b: Also catch keys from string concatenation patterns ---
# e.g. REGISTRY.put(mat.id() + "_ore", ...) -- extract from blockstate JSONs instead
# We'll handle this via cross-reference in Phase 9

# --- Phase 6: ModBlocks.get("key") -> reference edges ---
echo "=== Parsing ModBlocks.get calls ==="
ref_edges=0
while IFS= read -r line; do
    file=$(echo "$line" | cut -d: -f1)
    classname=$(basename "$file" .java)
    src_key="c:$classname"

    refkey=$(echo "$line" | grep -oP 'ModBlocks\.get\(\s*"?\K[^",)]+' | head -1)
    if [[ -n "$refkey" ]]; then
        label="${refkey#bicbiome:}"
        rkey="r:$label"
        if [[ -n "${NODE_IDS[$rkey]:-}" ]]; then
            add_edge "$src_key" "$rkey" "references"
            ref_edges=$((ref_edges + 1))
        fi
    fi
done < <(grep -rn 'ModBlocks\.get(' "$JAVA_ROOT" 2>/dev/null || true)

echo "  Found $ref_edges ModBlocks.get reference edges"

# --- Phase 7: TreeDefinitions.* constant references -> data edges ---
echo "=== Parsing TreeDefinitions references ==="
tree_edges=0
while IFS= read -r line; do
    file=$(echo "$line" | cut -d: -f1)
    classname=$(basename "$file" .java)
    src_key="c:$classname"

    # Extract the constant name (e.g. TUNG_NORMAL)
    constname=$(echo "$line" | grep -oP 'TreeDefinitions\.(?!ALL|byId)\K[A-Z_]+' | head -1)
    if [[ -n "$constname" ]]; then
        dkey="d:TreeDefinitions.$constname"
        add_node "$dkey" "TreeDefinitions.$constname" "data" "Trees" ""
        add_edge "$src_key" "$dkey" "references"
        tree_edges=$((tree_edges + 1))
    fi
done < <(grep -rn 'TreeDefinitions\.[A-Z]' "$JAVA_ROOT" 2>/dev/null || true)

echo "  Found $tree_edges TreeDefinitions reference edges"

# --- Phase 8: ZoneType.* enum references -> data edges ---
echo "=== Parsing ZoneType references ==="
zone_edges=0
while IFS= read -r line; do
    file=$(echo "$line" | cut -d: -f1)
    classname=$(basename "$file" .java)
    src_key="c:$classname"

    constname=$(echo "$line" | grep -oP 'ZoneType\.(?!values|valueOf)\K[A-Z_]+' | head -1)
    if [[ -n "$constname" ]]; then
        dkey="d:ZoneType.$constname"
        add_node "$dkey" "ZoneType.$constname" "data" "Zones" ""
        add_edge "$src_key" "$dkey" "references"
        zone_edges=$((zone_edges + 1))
    fi
done < <(grep -rn 'ZoneType\.[A-Z]' "$JAVA_ROOT" 2>/dev/null || true)

echo "  Found $zone_edges ZoneType reference edges"

# --- Phase 9: Asset nodes (blockstates, models, textures) ---
echo "=== Scanning assets ==="

bs_count=0
if [[ -d "$ASSETS_ROOT/blockstates" ]]; then
    while IFS= read -r bsfile; do
        bsname=$(basename "$bsfile" .json)
        key="a:bs:$bsname"
        system=$(classify_system "$bsname")
        relpath="blockstates/$bsname.json"
        add_node "$key" "$bsname.json" "asset" "$system" "$relpath"
        bs_count=$((bs_count + 1))
    done < <(find "$ASSETS_ROOT/blockstates" -name "*.json" -type f | sort)
fi
echo "  Found $bs_count blockstate assets"

model_count=0
if [[ -d "$ASSETS_ROOT/models" ]]; then
    while IFS= read -r modelfile; do
        relmodel="${modelfile#$ASSETS_ROOT/models/}"
        modelname=$(basename "$modelfile" .json)
        key="a:m:$relmodel"
        system=$(classify_system "$modelname")
        add_node "$key" "$relmodel" "asset" "$system" "models/$relmodel"
        model_count=$((model_count + 1))
    done < <(find "$ASSETS_ROOT/models" -name "*.json" -type f | sort)
fi
echo "  Found $model_count model assets"

tex_count=0
if [[ -d "$ASSETS_ROOT/textures" ]]; then
    while IFS= read -r texfile; do
        reltex="${texfile#$ASSETS_ROOT/textures/}"
        texname=$(basename "$texfile")
        key="a:t:$reltex"
        system=$(classify_system "$texname")
        add_node "$key" "$reltex" "texture" "$system" "textures/$reltex"
        tex_count=$((tex_count + 1))
    done < <(find "$ASSETS_ROOT/textures" -type f | sort)
fi
echo "  Found $tex_count texture assets"

# --- Phase 10: Cross-reference registry keys with blockstate JSONs ---
echo "=== Cross-referencing registry -> blockstate ==="
link_count=0
broken_count=0

for regkey in "${!REGISTRY_KEYS[@]}"; do
    # Strip namespace prefix for blockstate lookup
    bsname="${regkey#bicbiome:}"
    bs_key="a:bs:$bsname"
    r_key="r:$regkey"

    # Fix: sometimes the registry key IS the label (no namespace)
    if [[ -z "${NODE_IDS[$r_key]:-}" ]]; then
        r_key="r:$bsname"
    fi

    if [[ -n "${NODE_IDS[$bs_key]:-}" && -n "${NODE_IDS[$r_key]:-}" ]]; then
        add_edge "$r_key" "$bs_key" "asset_link"
        link_count=$((link_count + 1))
    else
        # Check if blockstate file exists at all
        if [[ ! -f "$ASSETS_ROOT/blockstates/$bsname.json" ]]; then
            echo "{ registry: \"$regkey\", expected: \"blockstates/$bsname.json\" }" >> "$BROKEN_FILE"
            broken_count=$((broken_count + 1))
        fi
    fi
done

echo "  Linked $link_count registry->blockstate pairs"
echo "  Found $broken_count broken chains"

# --- Phase 11: Link blockstates to models (parse blockstate JSON for model refs) ---
echo "=== Linking blockstates -> models ==="
bs_model_links=0
if [[ -d "$ASSETS_ROOT/blockstates" ]]; then
    while IFS= read -r bsfile; do
        bsname=$(basename "$bsfile" .json)
        bs_key="a:bs:$bsname"

        # Extract model references from blockstate JSON
        while IFS= read -r modelref; do
            # Model refs look like "bicbiomecraft:block/foo" or "block/foo"
            modelref="${modelref#bicbiomecraft:}"
            model_key="a:m:$modelref.json"
            if [[ -n "${NODE_IDS[$model_key]:-}" ]]; then
                add_edge "$bs_key" "$model_key" "asset_link"
                bs_model_links=$((bs_model_links + 1))
            fi
        done < <(grep -oP '"model"\s*:\s*"\K[^"]+' "$bsfile" 2>/dev/null | sort -u || true)
    done < <(find "$ASSETS_ROOT/blockstates" -name "*.json" -type f)
fi
echo "  Linked $bs_model_links blockstate->model pairs"

# --- Output: Generate dependency_data.js ---
echo "=== Generating $OUTPUT ==="

{
    echo "// Auto-generated by gen_graph.sh — DO NOT EDIT"
    echo "// Generated: $(date -Iseconds)"
    echo "// Nodes: $node_id | Edges: see below"
    echo ""
    echo "window.GRAPH_DATA = {"
    echo "  nodes: ["

    if [[ -f "$NODES_FILE" ]]; then
        # Add comma separation
        sed '$ ! s/$/,/' "$NODES_FILE" | sed 's/^/    /'
    fi

    echo "  ],"
    echo "  edges: ["

    if [[ -f "$EDGES_FILE" ]]; then
        # Deduplicate edges
        sort -u "$EDGES_FILE" | sed '$ ! s/$/,/' | sed 's/^/    /'
    fi

    echo "  ],"
    echo "  broken: ["

    if [[ -f "$BROKEN_FILE" ]]; then
        sort -u "$BROKEN_FILE" | sed '$ ! s/$/,/' | sed 's/^/    /'
    fi

    echo "  ],"
    echo "  generated: \"$(date -Iseconds)\""
    echo "};"
} > "$OUTPUT"

total_edges=0
if [[ -f "$EDGES_FILE" ]]; then
    total_edges=$(sort -u "$EDGES_FILE" | wc -l)
fi

echo ""
echo "=== DONE ==="
echo "  Nodes: $node_id"
echo "  Edges: $total_edges"
echo "  Broken chains: $broken_count"
echo "  Output: $OUTPUT"
echo ""

# Open the HTML viewer
if command -v xdg-open &>/dev/null; then
    echo "Opening $HTML in browser..."
    xdg-open "$HTML" &>/dev/null &
else
    echo "Open $HTML in a browser to view the graph."
fi
