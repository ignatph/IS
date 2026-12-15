import org.jsoup.Jsoup
import org.jsoup.Connection
import groovy.json.JsonOutput
import java.util.concurrent.TimeUnit
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.ConcurrentHashMap

try {
    def stage = Parameters
    if (stage == 'setup') {
        props.put('lab.shared', new ConcurrentHashMap([
            barrier: new CyclicBarrier(2), prefix: 'JM' + System.currentTimeMillis()
        ]))
        return 'ready'
    }
    def shared = props.get('lab.shared')
    def sync = { shared.barrier.await(20, TimeUnit.SECONDS) }
    int i = ctx.threadNum
    def base = props.getProperty('base', 'http://127.0.0.1:8080/labwork-is')
    def session = vars.getObject('session')
    def login = props.getProperty('user' + (i+1), 'student' + (i+1))
    def prefix = shared.prefix
    def get = { page, id = null ->
        def request = session.newRequest().url(base + '/' + page + '.xhtml')
        if (id != null) request.data('id', id)
        request.get()
    }
    def post = { doc, formId, button, fields = [:], payload = null ->
        def form = doc.getElementById(formId)
        assert form != null : "Missing form " + formId + " on " + doc.title()
        def req = session.newRequest().url(form.absUrl('action')).method(Connection.Method.POST)
        form.formData().each { field ->
            def el = form.getElementsByAttributeValue('name',field.key()).first()
            if (el?.attr('type') != 'submit' && el?.attr('type') != 'file' && !fields.containsKey(field.key()))
                req.data(field.key(), field.value())
        }
        fields.each { key, value -> req.data(key.toString(),value.toString()) }
        def submit = button ? doc.getElementById(formId + ':' + button) : form.selectFirst('input[type=submit]')
        req.data(submit.attr('name'), submit.val())
        if (payload != null) req.data('upload:file','works.json', new ByteArrayInputStream(payload.getBytes('UTF-8')), 'application/json')
        req.post()
    }
    def signIn = { user ->
        session = Jsoup.newSession().timeout(20000).maxBodySize(0)
        def password = props.getProperty(user)
        if (!password) throw new IllegalStateException('Missing local password property for ' + user)
        def doc = post(get('login'), 'auth','submit',['auth:login':user, 'auth:password':password])
        assert doc.getElementById('mainForm') != null : 'Login failed'
        vars.putObject('session',session)
    }
    def find = { name ->
        def page = get('index')
        def filter = page.selectFirst('form#mainForm input[type=text]').attr('name')
        def list = post(page, 'mainForm', null, [(filter):name])
        assert list.getElementById('mainForm') != null
        list.select('table.data tbody tr').findAll { it.childrenSize() > 1 && it.child(1).text().equalsIgnoreCase(name) }
    }
    def row = { name ->
        [name:name, coordinates:[x:1,y:1.5], difficulty:'HARD', minimalPoint:5,
         personalQualitiesMaximum:10, discipline:[name:prefix+'-disc',selfStudyHours:8],
         author:[name:prefix+'-author'+i,height:1.75,eyeColor:'GREEN',location:[x:1,y:2,z:3]]]
    }
    def upload = { records ->
        post(get('import'),'upload','submit',[:],JsonOutput.toJson(records))
    }
    def history = {
        def page = get('history')
        assert page.title().contains('История')
        page.select('table#history tbody tr').collect { it.children().collect { cell -> cell.text() } }
    }
    def result = { doc, error ->
        boolean success = doc.getElementById('mainForm') != null
        if (!success) assert doc.select('.error').text().contains(error) : doc.text().take(350)
        shared[stage+i] = success
        sync()
        assert shared[stage+'0'] != shared[stage+'1'] : "Expected exactly one successful request for " + stage
        success
    }
    def target = prefix + '-race'
    switch (stage) {
        case 'login':
            signIn(login)
            break
        case 'import':
            def name = prefix + '-batch'+i
            sync()
            def doc = upload([row(name), row(name+'-extra')])
            assert doc.getElementById('history') != null : doc.text().take(400)
            def ops = history()
            assert ops && ops.every { it[2] == login }
            assert ops[0][3..4] == ['Успешно','2']
            shared['op'+i] = ops[0][0]
            assert find(name).size() == 1 && find(name+'-extra').size() == 1
            break
        case 'duplicateImport':
            def name = prefix + '-same'
            def form = get('import')
            sync()
            def doc = post(form, 'upload','submit',[:],JsonOutput.toJson([row(name)]))
            boolean ok = doc.getElementById('history') != null
            if (!ok) assert doc.select('.error').text().contains('уже есть в дисциплине')
            shared['batch'+i] = ok
            sync()
            assert shared.batch0 != shared.batch1
            assert find(name).size() == 1
            assert history()[0][3..4] == (ok ? ['Успешно','1'] : ['Ошибка',''])
            break
        case 'rollback':
            def name = prefix + '-rollback'+i
            def bad = row(name+'-bad')
            bad.author.height = -2
            def doc = upload([row(name),bad])
            assert doc.select('.error').text().contains('Запись №2') : doc.text().take(400)
            assert find(name).isEmpty() && find(bad.name).isEmpty()
            def ops = history()
            assert ops[0][3..4] == ['Ошибка','']
            assert ops.every { it[2] == login }
            break
        case 'invalid':
            def name = prefix + '-invalid'+i
            def doc = upload([row(name),row(name.toUpperCase())])
            assert doc.select('.error').text().contains('уже есть в дисциплине')
            assert find(name).isEmpty()
            def broken = post(get('import'),'upload','submit',[:],'[{')
            assert broken.select('.error').text().contains('JSON')
            assert history()[0][3..4] == ['Ошибка','']
            break
        case 'create':
            def form = get('create')
            def matches = form.getElementById('work:discSel').select('option').findAll { it.text().endsWith(prefix+'-disc') }
            assert matches.size() == 1
            def disc = matches.first()
            sync()
            def doc = post(form,'work','save',['work:name':(i ? '  '+target.toUpperCase()+'  ' : target),
                'work:cx':'4','work:cy':'3','work:discSel':disc.val()])
            result(doc,'уже есть в дисциплине')
            def records = find(target)
            assert records.size() == 1
            vars.put('id',records[0].child(0).text())
            break
        case 'edit':
            def form = get('edit', vars.get('id'))
            sync()
            result(post(form,'work','save',['work:desc':'winner'+i]),'уже изменились')
            def records = find(target)
            assert records.size() == 1
            assert records[0].child(4).text() == (shared.edit0 ? 'winner0' : 'winner1')
            break
        case 'delete':
            def form = get('delete', vars.get('id'))
            sync()
            result(post(form,'work','remove'),'уже удалена')
            assert find(target).isEmpty()
            break
        case 'mixed':
            def name = prefix + '-same'
            def id = find(name)[0].child(0).text()
            def form = get(i ? 'delete' : 'edit', id)
            sync()
            def doc = i ? post(form,'work','remove') : post(form,'work','save',['work:desc':'mixed'])
            result(doc, i ? 'уже изменились' : 'уже удалена')
            def records = find(name)
            if (shared.mixed1) {
                assert records.isEmpty()
            } else {
                assert records.size() == 1
                assert records[0].child(4).text() == 'mixed'
            }
            break
        case 'admin':
            if (i == 1) {
                assert history().every { it[2] == login }
            } else {
                signIn(props.getProperty('adminUser','admin'))
                def ids = history().collect { it[0] }
                assert ids.containsAll([shared.op0,shared.op1])
            }
            break
        default:
            throw new IllegalArgumentException(stage)
    }
    return prefix + ' ' + stage + ' ' + login
} catch (AssertionError failure) {
    throw new IllegalStateException(failure.message, failure)
}
