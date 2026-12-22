package vn.edu.hust.projectmanagement.demo;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class WorkflowTest {
    final DemoController api = new DemoController();
    final Instant now = Instant.parse("2030-01-01T00:00:00Z");
    final List<String> students = List.of("s1","s2");

    WorkflowTest() {
        api.ensure("manager");
        for (String m : students) api.profile(m,m,"Java",null);
    }

    Project project() {
        var t = api.course.group("s2",students,"web");
        api.team("teacher",t.id,"confirm",null,null);
        assertNull(t.project);
        api.team("manager",t.id,"finalize",null,"s1");
        api.team("teacher",t.id,"confirm",null,null);
        assertEquals(1,api.course.projects.size());
        return api.course.projects.get(t.project);
    }

    void race(Consumer<String> operation) throws Exception {
        var barrier = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> calls = new ArrayList<>();
            for (String m : students) calls.add(pool.submit(() -> {
                barrier.await(5,TimeUnit.SECONDS);
                try { operation.accept(m); return 200; }
                catch (ResponseStatusException e) { return e.getStatusCode().value(); }
            }));
            List<Integer> results = new ArrayList<>();
            for (var call : calls) results.add(call.get());
            assertEquals(List.of(200,409),results.stream().sorted().toList());
        }
    }

    @Test void mixedOrderAndRaces() throws Exception {
        for (String m : students) api.register(m,"web",null);
        api.draft("manager",2);
        var t = api.teams("s1").getFirst();
        assertNull(t.representative());
        api.team("manager",t.id(),"finalize",null,"s1");
        assertTrue(api.course.projects.isEmpty());
        race(m -> api.team(m,t.id(),"choose","web",null));
        api.team("teacher",t.id(),"confirm",null,null);
        var id = api.teams("s1").getFirst().project();
        api.team("teacher",t.id(),"reassign","ai",null);
        assertEquals("ai",api.course.projects.get(id).team.topic);
        var task = (Project.Task)api.create("s1",id,"API",Instant.now().plusSeconds(90));
        race(m -> api.task(m,id,task.id(),"claim",0,null,null,null));
        assertEquals(1,api.course.projects.get(id).tasks.get(task.id()).version());
    }

    @Test void profileAndCapacity() {
        api.profile("manager","s1",null,8);
        api.ensure("manager");
        assertEquals(8,api.course.profiles.get("s1").grade());
        assertThrows(ResponseStatusException.class, () -> api.profile("s1","s1",null,10));
        api.register("s1","ai",List.of("s1"));
        api.register("s2","ai",List.of("s2"));
        var t = api.teams("s2").getFirst();
        assertNull(t.topic());
        api.team("s2",t.id(),"choose","web",null);
        assertThrows(ResponseStatusException.class, () -> api.register("s2","web",null));
    }

    @Test void completeAndAppeal() {
        Project p = project();
        var t = p.create("s1","API",now.plusSeconds(20),now);
        var mine = p.save(t.claim("s2",0));
        var v1 = p.save(mine.update("s2",1,100,"draft"));
        var v2 = p.save(v1.update("s2",2,100,"final"));
        assertThrows(ResponseStatusException.class, () -> v2.approve(3,v1.updateId()));
        assertThrows(ResponseStatusException.class, () ->
            api.task("teacher",p.team.project,t.id(),"approve",3,null,null,v2.updateId()));
        api.task("s1",p.team.project,t.id(),"approve",3,null,null,v2.updateId());
        assertThrows(ResponseStatusException.class, () -> p.finish("teacher",now));
        p.open("teacher",Set.of("quality"),now.plusSeconds(1),now);
        var scores = Map.of("quality",8);
        p.review("s1","s2",scores,false,now);
        assertThrows(ResponseStatusException.class, () -> p.review("s1","s2",scores,false,now));
        assertThrows(ResponseStatusException.class, () -> p.review("s1","s1",scores,false,now));
        assertThrows(ResponseStatusException.class, () -> p.review("s1","s2",Map.of("quality",11),true,now));
        p.review("s2","s1",scores,false,now);
        p.review("s2","s1",Map.of("quality",6),true,now);
        Instant end = now.plusSeconds(1);
        assertThrows(ResponseStatusException.class, () -> p.review("s1","s2",scores,true,end));
        p.confirm("teacher",end);
        p.finish("teacher",end);
        assertThrows(ResponseStatusException.class, () -> p.myGrade("s2"));
        p.publish("teacher");
        assertEquals(9.0,p.myGrade("s2"));
        assertEquals(8.0,p.myGrade("s1"));
        p.appeal("s2","Check grade");
        p.resolve("teacher","s2","Accepted",9.5);
        assertEquals(9,p.appeals.get("s2").oldGrade());
        assertEquals(9.5,p.myGrade("s2"));
    }

    @Test void assignmentIsReserved() {
        var p = project();
        String id = p.team.project;
        var t = p.create("s1","API",now.plusSeconds(10),now);
        api.assign("s1",id,t.id(),"s2",0);
        assertThrows(ResponseStatusException.class, () -> api.task("s1",id,t.id(),"claim",1,null,null,null));
        assertThrows(ResponseStatusException.class, () -> api.task("s1",id,t.id(),"accept",1,null,null,null));
        api.task("s2",id,t.id(),"accept",1,null,null,null);
        api.task("s2",id,t.id(),"update",2,30,"Draft",null);
        assertThrows(ResponseStatusException.class, () -> api.task("s1",id,t.id(),"delete",3,null,null,null));
        assertEquals("s2",p.tasks.get(t.id()).owner());
    }

    @Test void missingIsNotZero() {
        var p = project();
        p.open("teacher",Set.of("quality"),now.plusSeconds(1),now);
        p.confirm("teacher",now.plusSeconds(2));
        assertNull(p.finals.get("s1").score());
        assertEquals(1,p.finals.get("s1").missing());
    }
}
