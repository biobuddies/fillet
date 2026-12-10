#include <Python.h>
#include <jni.h>

JNIEXPORT jstring JNICALL Java_es_biobuddi_felipy_MainActivity_greet(JNIEnv *env, jclass class) {
    Py_Initialize();
    PyObject *module = PyImport_ImportModule("felipy");
    PyObject *greeting = module ? PyObject_CallMethod(module, "greet", NULL) : NULL;
    if (!greeting) {
        PyErr_Print();
        return NULL;
    }
    return (*env)->NewStringUTF(env, PyUnicode_AsUTF8(greeting));
}
