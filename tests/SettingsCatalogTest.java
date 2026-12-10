package dev.chess.stockfish;

import java.util.*;
import java.nio.file.*;

/** Regression coverage for duplicate routes and misplaced/omitted settings. */
public final class SettingsCatalogTest {
    public static void main(String[] args)throws Exception{
        Set<String> pages=new HashSet<>(),features=new HashSet<>();
        for(SettingsCatalog.Page p:SettingsCatalog.PAGES){
            check(pages.add(p.id),"Duplicate route: "+p.id);
            for(String f:p.features)check(features.add(f),"Setting has multiple owners: "+f);
            Set<String> labels=new HashSet<>(),targets=new HashSet<>();
            for(SettingsCatalog.Page child:SettingsCatalog.children(p.id)){
                check(labels.add(child.title),"Duplicate menu label: "+child.title);
                check(targets.add(SettingsCatalog.resolve(child.id)),"Duplicate destination: "+child.id);
            }
        }
        Set<String> reached=new HashSet<>();walk("root",reached);check(reached.equals(pages),"Unreachable settings pages");
        Set<String> expected=new HashSet<>(Files.readAllLines(Paths.get(args[0])));check(features.equals(expected),"Missing or extra settings: "+difference(expected,features)+" / "+difference(features,expected));
        check(SettingsCatalog.page("engine").parent.equals("root"),"Stockfish must be directly accessible");
        check(SettingsCatalog.page("display").parent.equals("root"),"Display must be directly accessible");
        check(SettingsCatalog.page("appearance").parent.equals("root"),"Appearance must be directly accessible");
        check(SettingsCatalog.resolve("stockfish").equals("engine"),"Old Stockfish entry");
        check(SettingsCatalog.resolve("audio").equals("audio"),"Canonical sound route");
        check(SettingsCatalog.resolve("display").equals("display"),"Canonical display route");
        check(SettingsCatalog.resolve("studio_theme").equals("appearance"),"Legacy theme link");
        check(SettingsCatalog.resolve("not-a-page")==null,"Unknown links must not silently open a different page");
        List<String> order=Arrays.asList("Watch","Learn","Puzzles");Set<String> shown=new HashSet<>(Arrays.asList("Puzzles","Watch"));
        check(SettingsCatalog.orderedSelection(order,shown).equals(Arrays.asList("Watch","Puzzles")),"Reordering must affect visible tabs");
        System.out.println("PASS: "+pages.size()+" reachable pages, "+features.size()+" feature settings each with one owner, unique menu targets, old links, ordered tabs");
    }
    private static void walk(String id,Set<String> visited){check(visited.add(id),"Cycle in settings tree: "+id);for(SettingsCatalog.Page child:SettingsCatalog.children(id))walk(child.id,visited);}
    private static Set<String> difference(Set<String>a,Set<String>b){Set<String> copy=new HashSet<>(a);copy.removeAll(b);return copy;}
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
}
