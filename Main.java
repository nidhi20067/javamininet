import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.InetSocketAddress;
import java.util.*;
import java.util.stream.Collectors;

public class Main {
    static Map<String, String>           users     = new HashMap<>();
    static Map<String, String>           bios      = new HashMap<>();
    static Map<String, String>           avatars   = new HashMap<>();
    static Map<String, String>           sessions  = new HashMap<>();
    static Map<String, List<String>>     friends   = new HashMap<>();
    static List<Map<String, Object>>     posts     = new ArrayList<>();
    static List<Map<String, String>>     messages  = new ArrayList<>();
    static List<Map<String, String>>     notifications = new ArrayList<>();
    static int postIdCounter = 1;

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(4567), 0);
        server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(8));

        server.createContext("/register", ex -> {
            if (handleOptions(ex)) return;
            String[] p = body(ex).split(",", 2);
            if (p.length < 2 || p[0].trim().isBlank()) { sendJSON(ex, "{\"error\":\"Invalid\"}"); return; }
            String u = p[0].trim(), pw = p[1].trim();
            if (users.containsKey(u)) { sendJSON(ex, "{\"error\":\"Username taken\"}"); return; }
            users.put(u, pw); bios.put(u, ""); friends.put(u, new ArrayList<>());
            sendJSON(ex, "{\"status\":\"ok\",\"user\":\"" + u + "\"}");
        });

        server.createContext("/login", ex -> {
            if (handleOptions(ex)) return;
            String[] p = body(ex).split(",", 2);
            if (p.length < 2) { sendJSON(ex, "{\"status\":\"fail\"}"); return; }
            String u = p[0].trim(), pw = p[1].trim();
            if (users.containsKey(u) && users.get(u).equals(pw)) {
                String token = UUID.randomUUID().toString();
                sessions.put(token, u);
                String av = avatars.getOrDefault(u, "");
                sendJSON(ex, "{\"status\":\"ok\",\"user\":\"" + u + "\",\"token\":\"" + token + "\",\"avatar\":\"" + esc(av) + "\"}");
            } else { sendJSON(ex, "{\"status\":\"fail\"}"); }
        });

        server.createContext("/logout", ex -> {
            if (handleOptions(ex)) return;
            String t = getToken(ex); if (t != null) sessions.remove(t);
            sendJSON(ex, "{\"status\":\"ok\"}");
        });

        server.createContext("/whoami", ex -> {
            if (handleOptions(ex)) return;
            String u = getUser(ex);
            String av = u != null ? avatars.getOrDefault(u, "") : "";
            sendJSON(ex, "{\"user\":\"" + (u!=null?u:"") + "\",\"avatar\":\"" + esc(av) + "\"}");
        });

        server.createContext("/posts", ex -> {
            if (handleOptions(ex)) return;
            sendJSON(ex, postsToJSON(posts, getUser(ex)));
        });

        server.createContext("/post", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex);
            if (me == null) { sendJSON(ex, "{\"error\":\"Not logged in\"}"); return; }
            String b = body(ex);
            String content = b, image = "";
            if (b.contains("|||")) { String[] pts = b.split("\\|\\|\\|", 2); content = pts[0].trim(); image = pts[1].trim(); }
            if (content.isBlank() && image.isBlank()) { sendJSON(ex, "{\"error\":\"Empty\"}"); return; }
            Map<String, Object> post = new LinkedHashMap<>();
            post.put("id", postIdCounter++); post.put("user", me);
            post.put("content", content); post.put("image", image);
            post.put("likes", 0); post.put("likedBy", new ArrayList<String>());
            post.put("comments", new ArrayList<Map<String,String>>()); post.put("time", System.currentTimeMillis());
            posts.add(0, post);
            sendJSON(ex, "{\"status\":\"ok\"}");
        });

        server.createContext("/like", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex); if (me==null){sendJSON(ex,"{\"error\":\"Not logged in\"}");return;}
            int id = Integer.parseInt(body(ex).trim());
            for (Map<String,Object> p : posts) {
                if ((int)p.get("id")==id) {
                    @SuppressWarnings("unchecked") List<String> lb=(List<String>)p.get("likedBy");
                    if(lb.contains(me)){lb.remove(me);p.put("likes",(int)p.get("likes")-1);}
                    else{lb.add(me);p.put("likes",(int)p.get("likes")+1);String o=(String)p.get("user");if(!o.equals(me))addNotif(o,me+" liked your post","like");}
                }
            }
            sendJSON(ex, "{\"status\":\"ok\"}");
        });

        server.createContext("/comment", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex); if (me==null){sendJSON(ex,"{\"error\":\"Not logged in\"}");return;}
            String[] p = body(ex).split(",", 2); if(p.length<2){sendJSON(ex,"{\"error\":\"Invalid\"}");return;}
            int id = Integer.parseInt(p[0].trim()); String text = p[1].trim();
            for (Map<String,Object> post : posts) {
                if ((int)post.get("id")==id) {
                    @SuppressWarnings("unchecked") List<Map<String,String>> comments=(List<Map<String,String>>)post.get("comments");
                    Map<String,String> c=new LinkedHashMap<>();c.put("user",me);c.put("text",text);c.put("time",String.valueOf(System.currentTimeMillis()));
                    comments.add(c);String o=(String)post.get("user");if(!o.equals(me))addNotif(o,me+" commented","comment");
                }
            }
            sendJSON(ex, "{\"status\":\"ok\"}");
        });

        server.createContext("/delete", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex); if(me==null){sendJSON(ex,"{\"error\":\"Not logged in\"}");return;}
            int id = Integer.parseInt(body(ex).trim());
            posts.removeIf(p->(int)p.get("id")==id&&p.get("user").equals(me));
            sendJSON(ex, "{\"status\":\"ok\"}");
        });

        server.createContext("/add-friend", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex); if(me==null){sendJSON(ex,"{\"error\":\"Not logged in\"}");return;}
            String target = body(ex).trim();
            if(!users.containsKey(target)){sendJSON(ex,"{\"error\":\"User not found\"}");return;}
            if(target.equals(me)){sendJSON(ex,"{\"error\":\"Cannot add yourself\"}");return;}
            friends.computeIfAbsent(me,k->new ArrayList<>());
            if(!friends.get(me).contains(target)){friends.get(me).add(target);addNotif(target,me+" added you as a friend","friend");}
            sendJSON(ex, "{\"status\":\"ok\"}");
        });

        server.createContext("/remove-friend", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex); if(me==null){sendJSON(ex,"{\"error\":\"ok\"}");return;}
            friends.computeIfAbsent(me,k->new ArrayList<>()).remove(body(ex).trim());
            sendJSON(ex, "{\"status\":\"ok\"}");
        });

        server.createContext("/friends", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex); if(me==null){sendJSON(ex,"[]");return;}
            List<String> f = friends.getOrDefault(me, new ArrayList<>());
            sendJSON(ex, "["+f.stream().map(u->"\""+u+"\"").collect(Collectors.joining(","))+"]");
        });

        server.createContext("/users", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex);
            List<String> myFriends = friends.getOrDefault(me, new ArrayList<>());
            String json = "["+users.keySet().stream().filter(u->!u.equals(me))
                .map(u->"{\"user\":\""+u+"\",\"bio\":\""+esc(bios.getOrDefault(u,""))+
                    "\",\"avatar\":\""+esc(avatars.getOrDefault(u,""))+"\",\"friend\":"+myFriends.contains(u)+"}")
                .collect(Collectors.joining(","))+"]";
            sendJSON(ex, json);
        });

        server.createContext("/profile", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex);
            String raw = body(ex).trim();
            final String target = raw.isBlank() ? me : raw;
            if(target==null||!users.containsKey(target)){sendJSON(ex,"{\"error\":\"Not found\"}");return;}
            List<Map<String,Object>> up = posts.stream().filter(p->p.get("user").equals(target)).collect(Collectors.toList());
            List<String> f = friends.getOrDefault(target, new ArrayList<>());
            boolean isFriend = friends.getOrDefault(me,new ArrayList<>()).contains(target);
            sendJSON(ex, "{\"user\":\""+target+"\",\"bio\":\""+esc(bios.getOrDefault(target,""))+
                "\",\"avatar\":\""+esc(avatars.getOrDefault(target,""))+
                "\",\"postCount\":"+up.size()+",\"friendCount\":"+f.size()+
                ",\"isFriend\":"+isFriend+",\"posts\":"+postsToJSON(up,me)+"}");
        });

        server.createContext("/update-bio", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex); if(me==null){sendJSON(ex,"{\"error\":\"Not logged in\"}");return;}
            bios.put(me, body(ex).trim()); sendJSON(ex, "{\"status\":\"ok\"}");
        });

        server.createContext("/upload-avatar", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex); if(me==null){sendJSON(ex,"{\"error\":\"Not logged in\"}");return;}
            avatars.put(me, body(ex).trim()); sendJSON(ex, "{\"status\":\"ok\"}");
        });

        server.createContext("/send", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex); if(me==null){sendJSON(ex,"{\"error\":\"Not logged in\"}");return;}
            String[] p = body(ex).split(",", 2); if(p.length<2){sendJSON(ex,"{\"error\":\"Invalid\"}");return;}
            String to=p[0].trim(), text=p[1].trim();
            if(!users.containsKey(to)){sendJSON(ex,"{\"error\":\"User not found\"}");return;}
            Map<String,String> msg=new LinkedHashMap<>();
            msg.put("from",me);msg.put("to",to);msg.put("text",text);msg.put("time",String.valueOf(System.currentTimeMillis()));
            messages.add(msg); addNotif(to, me+" sent you a message","message");
            sendJSON(ex, "{\"status\":\"ok\"}");
        });

        server.createContext("/messages", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex); if(me==null){sendJSON(ex,"[]");return;}
            String peer = body(ex).trim();
            List<Map<String,String>> chat = messages.stream()
                .filter(m->(m.get("from").equals(me)&&m.get("to").equals(peer))||(m.get("from").equals(peer)&&m.get("to").equals(me)))
                .collect(Collectors.toList());
            sendJSON(ex, "["+chat.stream().map(m->
                "{\"from\":\""+m.get("from")+"\",\"to\":\""+m.get("to")+"\",\"text\":\""+esc(m.get("text"))+"\",\"time\":\""+m.get("time")+"\"}"
            ).collect(Collectors.joining(","))+"]");
        });

        server.createContext("/inbox", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex); if(me==null){sendJSON(ex,"[]");return;}
            Set<String> peers = new LinkedHashSet<>();
            for(Map<String,String> m:messages){if(m.get("from").equals(me))peers.add(m.get("to"));if(m.get("to").equals(me))peers.add(m.get("from"));}
            String json="["+peers.stream().map(u->"{\"user\":\""+u+"\",\"avatar\":\""+esc(avatars.getOrDefault(u,""))+"\"}").collect(Collectors.joining(","))+"]";
            sendJSON(ex, json);
        });

        server.createContext("/notifications", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex); if(me==null){sendJSON(ex,"[]");return;}
            List<Map<String,String>> mine = notifications.stream().filter(n->n.get("to").equals(me)).collect(Collectors.toList());
            Collections.reverse(mine);
            sendJSON(ex, "["+mine.stream().map(n->
                "{\"text\":\""+esc(n.get("text"))+"\",\"type\":\""+n.get("type")+"\",\"time\":\""+n.get("time")+"\"}"
            ).collect(Collectors.joining(","))+"]");
        });

        server.createContext("/notif-count", ex -> {
            if (handleOptions(ex)) return;
            String me = getUser(ex); if(me==null){sendJSON(ex,"{\"count\":0}");return;}
            long count = notifications.stream().filter(n->n.get("to").equals(me)&&"unread".equals(n.get("read"))).count();
            sendJSON(ex, "{\"count\":"+count+"}");
        });

        server.start();
        System.out.println("✦ MiniNet running → http://localhost:4567");
    }

    static String getToken(HttpExchange ex){String a=ex.getRequestHeaders().getFirst("Authorization");return(a!=null&&a.startsWith("Bearer "))?a.substring(7):null;}
    static String getUser(HttpExchange ex){String t=getToken(ex);return t!=null?sessions.get(t):null;}
    static void addNotif(String to,String text,String type){Map<String,String> n=new LinkedHashMap<>();n.put("to",to);n.put("text",text);n.put("type",type);n.put("time",String.valueOf(System.currentTimeMillis()));n.put("read","unread");notifications.add(n);}
    static boolean handleOptions(HttpExchange ex) throws IOException {
        ex.getResponseHeaders().add("Access-Control-Allow-Origin","*");
        ex.getResponseHeaders().add("Access-Control-Allow-Methods","GET,POST,OPTIONS");
        ex.getResponseHeaders().add("Access-Control-Allow-Headers","Content-Type,Authorization");
        if("OPTIONS".equals(ex.getRequestMethod())){ex.sendResponseHeaders(204,-1);return true;}return false;
    }
    static String body(HttpExchange ex) throws IOException {return new String(ex.getRequestBody().readAllBytes());}
    static void sendJSON(HttpExchange ex,String json) throws IOException {
        ex.getResponseHeaders().add("Content-Type","application/json");
        byte[] bytes=json.getBytes("UTF-8");ex.sendResponseHeaders(200,bytes.length);
        OutputStream os=ex.getResponseBody();os.write(bytes);os.close();
    }
    static String esc(String s){if(s==null)return"";return s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","");}
    @SuppressWarnings("unchecked")
    static String postsToJSON(List<Map<String,Object>> list, String me){
        return "["+list.stream().map(p->{
            List<String> lb=(List<String>)p.get("likedBy");
            List<Map<String,String>> comments=(List<Map<String,String>>)p.get("comments");
            boolean liked=lb!=null&&me!=null&&lb.contains(me);
            String img=esc((String)p.getOrDefault("image",""));
            String cJSON="["+(comments==null?"":comments.stream().map(c->
                "{\"user\":\""+c.get("user")+"\",\"text\":\""+esc(c.get("text"))+"\",\"time\":\""+c.get("time")+"\"}"
            ).collect(Collectors.joining(",")))+"]";
            return "{\"id\":"+p.get("id")+",\"user\":\""+p.get("user")+"\",\"content\":\""+esc((String)p.get("content"))+
                "\",\"image\":\""+img+"\",\"likes\":"+p.get("likes")+",\"liked\":"+liked+",\"time\":"+p.get("time")+",\"comments\":"+cJSON+"}";
        }).collect(Collectors.joining(","))+"]";
    }
}
